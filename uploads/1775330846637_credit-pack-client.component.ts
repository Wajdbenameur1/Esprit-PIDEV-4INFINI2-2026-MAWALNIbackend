import { Component, OnInit, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { CreditPackClientService } from './credit-pack-client.service';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-credit-pack-client',
  templateUrl: './credit-pack-client.component.html',
  styleUrls: ['./credit-pack-client.component.css']
})
export class CreditPackClientComponent implements OnInit, OnDestroy {

  packs: any[]         = [];
  selectedPack: any    = null;
  selectedProject: any = null;
  packForm: any        = null;
  projectForm!: FormGroup;
  documents: any[]     = [];

  selectedFilesMap: { [index: number]: File } = {};

  successMessage  = '';
  errorMessage    = '';
  userId          = 1;
  isSubmitting    = false;
  isEditMode      = false;
  isViewMode      = false;
  isLoading       = false;

  calculatedMaxAmount: number | null = null;
  previewWarning  = '';
  isLoadingAmount = false;

  packEmojis = ['🏠', '🚗', '💼', '🎓', '🏥', '🌱', '⚡', '🏗️'];

  private querySub!: Subscription;

  constructor(
    private fb: FormBuilder,
    private packService: CreditPackClientService,
    private router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.querySub = this.route.queryParams.subscribe(params => {
      this.resetState();
      const editId = params['edit'];
      const viewId = params['view'];

      if (editId) {
        this.isEditMode = true;
        this.loadProject(Number(editId), true);
      } else if (viewId) {
        this.isViewMode = true;
        this.loadProject(Number(viewId), false);
      } else {
        this.loadPacks();
      }
    });
  }

  ngOnDestroy(): void {
    if (this.querySub) this.querySub.unsubscribe();
  }

  private resetState(): void {
    this.isEditMode          = false;
    this.isViewMode          = false;
    this.selectedPack        = null;
    this.selectedProject     = null;
    this.packForm            = null;
    this.documents           = [];
    this.selectedFilesMap    = {};
    this.successMessage      = '';
    this.errorMessage        = '';
    this.isLoading           = false;
    this.packs               = [];
    this.calculatedMaxAmount = null;
    this.previewWarning      = '';
    this.isLoadingAmount     = false;
  }

  private loadProject(projectId: number, editable: boolean): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.packService.getProjectById(projectId, this.userId).subscribe({
      next: project => {
        this.selectedProject = project;
        this.selectedPack    = project.creditPack;
        this.calculatedMaxAmount = project.calculatedMaxAmount ?? null;

        if (!project.creditPack?.packId) {
          this.errorMessage = 'Pack de crédit introuvable pour cette demande.';
          this.isLoading = false;
          return;
        }

        this.loadPreviewAmount(project.creditPack.packId);

        this.packService.getPackForm(project.creditPack.packId).subscribe({
          next: res => {
            this.packForm = res;
            this.buildForm(res.fields?.map((f: any) => f.fieldKey) || []);

            if (project.dynamicFields) {
              try {
                const dynamic = typeof project.dynamicFields === 'string'
                  ? JSON.parse(project.dynamicFields)
                  : project.dynamicFields;
                this.projectForm.patchValue(dynamic);
              } catch (e) {
                console.error('Erreur parse dynamicFields :', e);
              }
            }

            if (!editable) this.projectForm.disable();

            this.packService.getDocumentsByProject(projectId).subscribe({
              next: docs => { this.documents = docs || []; this.isLoading = false; },
              error: ()   => { this.documents = [];         this.isLoading = false; }
            });
          },
          error: () => {
            this.errorMessage = 'Impossible de charger le formulaire du pack.';
            this.isLoading = false;
          }
        });
      },
      error: () => {
        this.errorMessage = 'Impossible de charger la demande.';
        this.isLoading = false;
      }
    });
  }

  loadPacks(): void {
    this.isLoading = true;
    this.packService.getCreditPacks().subscribe({
      next: res => { this.packs = res || []; this.isLoading = false; },
      error: ()  => { this.errorMessage = 'Impossible de charger les packs.'; this.isLoading = false; }
    });
  }

  selectPack(pack: any): void {
    this.selectedPack        = pack;
    this.selectedProject     = null;
    this.calculatedMaxAmount = null;
    this.previewWarning      = '';
    this.selectedFilesMap    = {};

    this.packService.getPackForm(pack.packId).subscribe({
      next: res => {
        this.packForm = res;
        this.buildForm(res.fields?.map((f: any) => f.fieldKey) || []);
      },
      error: () => this.errorMessage = 'Impossible de charger le formulaire.'
    });

    this.loadPreviewAmount(pack.packId);
  }

  private loadPreviewAmount(packId: number): void {
    this.isLoadingAmount = true;
    this.packService.getPreviewAmount(packId).subscribe({
      next: res => {
        this.calculatedMaxAmount = res.calculatedMaxAmount ?? null;
        this.previewWarning      = res.warning || '';
        this.isLoadingAmount     = false;
      },
      error: () => { this.isLoadingAmount = false; }
    });
  }

  buildForm(fieldKeys: string[]): void {
    const group: { [key: string]: any } = {};
    fieldKeys.forEach(key => group[key] = ['']);
    this.projectForm = this.fb.group(group);
  }

  onFileChange(event: any, index: number): void {
    const file = event.target.files?.[0];
    if (file) {
      this.selectedFilesMap[index] = file;
    }
  }

  getFileName(index: number): string {
    return this.selectedFilesMap[index]?.name || '';
  }

  // Retourne le document déjà uploadé pour un index donné (en mode edit/view)
  getExistingDoc(index: number): any {
    return this.documents?.[index] ?? null;
  }

  // Nom affiché : nouveau fichier sélectionné OU nom du fichier existant
  getDisplayFileName(index: number): string {
    if (this.selectedFilesMap[index]) {
      return this.selectedFilesMap[index].name;
    }
    const doc = this.getExistingDoc(index);
    if (doc?.filePath) {
      return doc.filePath.split('/').pop() || doc.documentType || 'Document existant';
    }
    return '';
  }

  // Vérifie si un document existant est présent pour cet index
  hasExistingDoc(index: number): boolean {
    return !!this.getExistingDoc(index)?.filePath;
  }

  submitProject(): void {
    if (!this.projectForm.valid) {
      this.errorMessage = 'Veuillez remplir tous les champs requis';
      this.projectForm.markAllAsTouched();
      return;
    }
    if (!this.selectedPack) { this.errorMessage = 'Aucun pack sélectionné'; return; }

    const requiredCount = this.packForm?.documents?.length || 0;
    const newFilesCount  = Object.keys(this.selectedFilesMap).length;
    // En mode édition, les documents existants comptent comme fournis
    const existingCount  = this.isEditMode ? (this.documents?.length || 0) : 0;
    const filledCount    = newFilesCount + (existingCount - newFilesCount > 0 ? existingCount - newFilesCount : 0);

    if (requiredCount > 0 && filledCount < requiredCount && newFilesCount < requiredCount && !this.isEditMode) {
      this.errorMessage = `Veuillez fournir les ${requiredCount} document(s) requis (${newFilesCount}/${requiredCount} fourni(s))`;
      return;
    }

    this.isSubmitting   = true;
    this.successMessage = '';
    this.errorMessage   = '';

    const formData = new FormData();
    formData.append('project', new Blob(
      [JSON.stringify(this.projectForm.getRawValue())],
      { type: 'application/json' }
    ));

    Object.keys(this.selectedFilesMap)
      .sort((a, b) => Number(a) - Number(b))
      .forEach(idx => formData.append('documents', this.selectedFilesMap[Number(idx)]));

    const obs$ = this.isEditMode && this.selectedProject?.projectId
      ? this.packService.updateProject(this.selectedProject.projectId, formData, this.userId)
      : this.packService.submitProject(this.selectedPack.packId, formData, this.userId);

    obs$.subscribe({
      next: () => {
        this.successMessage = this.isEditMode
          ? '✅ Demande mise à jour !'
          : '✅ Demande créée avec succès !';
        // ✅ FIX : navigation vers le bon chemin /client/mes-demandes
        setTimeout(() => this.router.navigate(['/client/mes-demandes']), 1500);
      },
      error: err => {
        this.errorMessage = err.error?.message || "Erreur lors de l'envoi";
        this.isSubmitting = false;
      },
      complete: () => this.isSubmitting = false
    });
  }

  downloadDoc(doc: any): void {
    if (!doc?.filePath) return;
    const url  = `http://localhost:8082/${doc.filePath.replace(/\\/g, '/')}`;
    const link = document.createElement('a');
    link.href     = url;
    link.download = doc.documentType + '_' + (doc.filePath.split('/').pop() || 'document');
    link.target   = '_blank';
    link.click();
  }

  // ✅ FIX : navigation vers le bon chemin /client/mes-demandes
  goToMyRequests(): void {
    this.router.navigate(['/client/mes-demandes']);
  }
}
