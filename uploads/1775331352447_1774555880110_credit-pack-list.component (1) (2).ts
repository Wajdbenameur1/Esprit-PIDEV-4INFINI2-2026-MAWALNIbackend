import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { CreditPackService } from '../credit-pack.service';

@Component({
  selector: 'app-credit-pack-list',
  templateUrl: './credit-pack-list.component.html',
  styleUrls: ['./credit-pack-list.component.css']
})
export class CreditPackListComponent implements OnInit {

  packs: any[] = [];
  isLoading = false;
  isDeleting = false;
  errorMessage = '';
  packToDelete: any = null;

  constructor(private packService: CreditPackService, private router: Router) {}

  ngOnInit(): void {
    this.loadPacks();
  }

  loadPacks(): void {
    this.isLoading = true;
    this.errorMessage = '';
    this.packService.getAllPacks().subscribe({
      next: data => {
        this.packs = data;
        // ← DEBUG : voir le vrai nom du champ ID dans la console
        if (data.length > 0) console.log('Clés du premier pack:', Object.keys(data[0]), data[0]);
        this.isLoading = false;
      },
      error: (err) => {
        this.errorMessage = 'Erreur lors du chargement des packs.';
        this.isLoading = false;
      }
    });
  }

  // Récupère l'ID du pack peu importe le nom du champ (packId ou id)
  private getId(pack: any): number {
    return pack.packId ?? pack.id;
  }

  viewPack(pack: any): void {
    this.router.navigate(['/admin/credit-packs', this.getId(pack)]);
  }

  editPack(pack: any): void {
    this.router.navigate(['/admin/credit-packs', this.getId(pack), 'edit']);
  }

  confirmDelete(pack: any): void {
    this.packToDelete = pack;
    this.errorMessage = '';
  }

  cancelDelete(): void {
    this.packToDelete = null;
  }

  deletePack(): void {
    if (!this.packToDelete) return;

    const id = this.getId(this.packToDelete);
    console.log('Suppression du pack ID:', id);

    this.isDeleting = true;
    this.packService.deletePack(id).subscribe({
      next: () => {
        // Recharge la liste complète depuis le backend après suppression
        this.packToDelete = null;
        this.isDeleting = false;
        this.loadPacks();
      },
      error: (err) => {
        console.error('Erreur suppression:', err);
        this.errorMessage = `Erreur (${err.status}) : ${err.error?.message || err.statusText}`;
        this.isDeleting = false;
        this.packToDelete = null;
      }
    });
  }
}
