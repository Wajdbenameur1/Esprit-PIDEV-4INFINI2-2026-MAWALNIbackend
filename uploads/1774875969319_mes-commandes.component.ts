import { Component, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../../../services/auth.service';
import { Command } from '../../../models/command.model';
import { Payment } from '../../../models/payment.model';
import { PaymentService } from '../../../services/payment.service';

interface CommandRow extends Command {
  payment?: Payment;
  paymentLoaded?: boolean;
  showPayForm?: boolean;
  payLoading?: boolean;
  payError?: string;
  payTransactionId?: string;
  payTotalAmount?: string;
}

@Component({
  selector: 'app-mes-commandes',
  templateUrl: './mes-commandes.component.html',
  styleUrls: ['./mes-commandes.component.css']
})
export class MesCommandesComponent implements OnInit {

  rows: CommandRow[] = [];
  loading        = true;
  errorMessage   = '';
  successMessage = '';

  private apiBase = 'http://localhost:8082/api';

  constructor(
    private http: HttpClient,
    private paymentService: PaymentService,
    public  authService: AuthService
  ) {}

  ngOnInit(): void {
    this.loadCommandes();
  }

  loadCommandes(): void {
    const userId = this.authService.currentUser?.userId;
    if (!userId) {
      this.loading = false;
      return;
    }

    // ✅ Utiliser l'endpoint filtré /user/{userId} au lieu de tout charger
    this.http.get<Command[]>(`${this.apiBase}/commands/user/${userId}`).subscribe({
      next: (mine) => {
        this.rows = mine.map(c => ({
          ...c,
          paymentLoaded: false,
          showPayForm: false,
          payTransactionId: '',
          payError: ''
        }));
        this.rows.forEach(row => this.loadPayment(row));
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Impossible de charger vos commandes.';
        this.loading = false;
      }
    });
  }

  loadPayment(row: CommandRow): void {
    if (!row.commandId) return;
    this.paymentService.getByCommandId(row.commandId).subscribe({
      next: (p) => {
        row.payment       = p;
        row.paymentLoaded = true;
        row.payTotalAmount = this.calcTotal(p);
      },
      error: () => {
        row.paymentLoaded = true; // pas de paiement encore, ce n'est pas une erreur
      }
    });
  }

  calcTotal(p: Payment): string {
    const amount      = parseFloat(p.amount      || '0');
    const tax         = parseFloat(p.tax         || '0');
    const feeProvider = parseFloat(p.feeProvider || '0');
    return (amount + tax + feeProvider).toFixed(2);
  }

  togglePayForm(row: CommandRow): void {
    row.showPayForm = !row.showPayForm;
    row.payError    = '';
  }

  payer(row: CommandRow): void {
    if (!row.payment?.paymentId) return;
    row.payLoading = true;
    row.payError   = '';

    const updatedPayment: Payment = {
      ...row.payment,
      transactionId: row.payTransactionId || row.payment.transactionId,
      status: 'SUCCESS'
    };

    this.paymentService.update(row.payment.paymentId, updatedPayment).subscribe({
      next: (p) => {
        row.payment        = p;
        row.payTotalAmount = this.calcTotal(p);
        row.showPayForm    = false;
        row.payLoading     = false;
        this.successMessage = `Paiement de la commande #${row.commandId} effectué avec succès.`;
        setTimeout(() => (this.successMessage = ''), 4000);
      },
      error: (err) => {
        row.payLoading = false;
        row.payError   = err.error?.error || 'Erreur lors du paiement.';
      }
    });
  }

  getStatusClass(status = ''): string {
    switch (status) {
      case 'COMPLETED': return 'status-confirmed';
      case 'CANCELLED': return 'status-cancelled';
      default:          return 'status-pending';
    }
  }

  getStatusLabel(status = ''): string {
    switch (status) {
      case 'COMPLETED': return 'Confirmée';
      case 'CANCELLED': return 'Annulée';
      default:          return 'En attente';
    }
  }

  getPayStatusClass(status = ''): string {
    switch (status) {
      case 'SUCCESS': return 'pay-success';
      case 'FAILED':  return 'pay-failed';
      default:        return 'pay-pending';
    }
  }
}