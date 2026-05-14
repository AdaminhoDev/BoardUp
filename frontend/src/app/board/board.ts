import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { CdkDragDrop, DragDropModule, moveItemInArray, transferArrayItem } from '@angular/cdk/drag-drop';
import { CardService } from '../core/services/card.service';
import { ProjectService } from '../core/services/project.service';
import { BoardResponse, CardResponse, CardStatus, KanbanColumn } from '../core/models/project.models';

// CdkDragDrop : événement émis quand un élément est déposé dans une liste.
// moveItemInArray   → déplacement dans la même colonne
// transferArrayItem → déplacement vers une autre colonne

@Component({
  selector: 'app-board',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatIconModule,
    MatToolbarModule,
    MatFormFieldModule,
    MatInputModule,
    DragDropModule,
  ],
  templateUrl: './board.html',
  styleUrl: './board.scss',
})
export class Board implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cardService = inject(CardService);
  private projectService = inject(ProjectService);
  private fb = inject(FormBuilder);

  projectId!: number;
  boardId!: number;
  board: BoardResponse | null = null;

  // Les 3 colonnes du Kanban — on y stocke les cards directement pour que CDK puisse les manipuler
  columns: KanbanColumn[] = [
    { status: 'TODO',        label: 'À faire',      cards: [] },
    { status: 'IN_PROGRESS', label: 'En cours',     cards: [] },
    { status: 'DONE',        label: 'Terminé',      cards: [] },
  ];

  // IDs des colonnes pour connecter les listes CDK entre elles
  columnIds = this.columns.map(c => c.status);

  // Formulaire d'ajout de carte (un par colonne — on track la colonne active)
  activeAddColumn: CardStatus | null = null;
  addForm = this.fb.group({ title: ['', Validators.required] });

  ngOnInit() {
    this.projectId = Number(this.route.snapshot.params['projectId']);
    this.boardId   = Number(this.route.snapshot.params['boardId']);
    this.loadBoard();
    this.loadCards();
  }

  private loadBoard() {
    this.projectService.getBoard(this.boardId).subscribe(b => (this.board = b));
  }

  private loadCards() {
    this.cardService.getCards(this.boardId).subscribe(cards => {
      // On répartit les cards dans leur colonne respective
      this.columns.forEach(col => {
        col.cards = cards
          .filter(c => c.status === col.status)
          .sort((a, b) => a.position - b.position);
      });
    });
  }

  // cdkDropListDropped : appelé quand l'utilisateur lâche une carte
  onDrop(event: CdkDragDrop<CardResponse[]>, targetColumn: KanbanColumn) {
    if (event.previousContainer === event.container) {
      // Même colonne → juste réordonner
      moveItemInArray(targetColumn.cards, event.previousIndex, event.currentIndex);
    } else {
      // Colonne différente → déplacer l'élément + mettre à jour le statut via API
      transferArrayItem(
        event.previousContainer.data,
        event.container.data,
        event.previousIndex,
        event.currentIndex
      );
    }

    // Dans les deux cas, on sauvegarde la nouvelle position et le nouveau statut
    const movedCard = targetColumn.cards[event.currentIndex];
    this.cardService.moveCard(this.boardId, movedCard.id, {
      status: targetColumn.status,
      position: event.currentIndex,
    }).subscribe();
  }

  showAddForm(status: CardStatus) {
    this.activeAddColumn = status;
    this.addForm.reset();
  }

  onAddCard(column: KanbanColumn) {
    if (this.addForm.invalid) return;
    this.cardService.createCard(this.boardId, {
      title: this.addForm.value.title!,
      status: column.status,
    }).subscribe(card => {
      column.cards.push(card);
      this.activeAddColumn = null;
      this.addForm.reset();
    });
  }

  deleteCard(column: KanbanColumn, card: CardResponse) {
    this.cardService.deleteCard(this.boardId, card.id).subscribe(() => {
      column.cards = column.cards.filter(c => c.id !== card.id);
    });
  }

  goBack() {
    this.router.navigate(['/projects', this.projectId]);
  }
}
