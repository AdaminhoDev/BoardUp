import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AsyncPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { BehaviorSubject, switchMap } from 'rxjs';
import { tap } from 'rxjs/operators';
import { ProjectService } from '../core/services/project.service';
import { BoardResponse, ProjectResponse } from '../core/models/project.models';

// ActivatedRoute : service Angular qui expose les paramètres de l'URL courante.
// Ici on lit :projectId depuis /projects/:projectId

@Component({
  selector: 'app-project-detail',
  imports: [
    AsyncPipe,
    RouterLink,
    ReactiveFormsModule,
    MatButtonModule,
    MatIconModule,
    MatToolbarModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './project-detail.html',
  styleUrl: './project-detail.scss',
})
export class ProjectDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private projectService = inject(ProjectService);
  private fb = inject(FormBuilder);

  projectId!: number;
  project: ProjectResponse | null = null;

  private boardsSubject = new BehaviorSubject<BoardResponse[]>([]);
  boards$ = this.boardsSubject.asObservable();

  showCreateForm = false;
  createForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
  });

  ngOnInit() {
    // route.snapshot.params : lecture ponctuelle des paramètres d'URL (pas réactive)
    this.projectId = Number(this.route.snapshot.params['projectId']);
    this.loadData();
  }

  private loadData() {
    this.projectService.getProject(this.projectId).subscribe(p => (this.project = p));
    this.projectService.getBoards(this.projectId).subscribe(boards =>
      this.boardsSubject.next(boards)
    );
  }

  onCreateBoard() {
    if (this.createForm.invalid) return;
    this.projectService.createBoard(this.projectId, { name: this.createForm.value.name! })
      .pipe(tap(board => this.boardsSubject.next([...this.boardsSubject.value, board])))
      .subscribe(() => {
        this.showCreateForm = false;
        this.createForm.reset();
      });
  }

  openBoard(board: BoardResponse) {
    // Router.navigate() : navigation programmatique (sans lien HTML)
    this.router.navigate(['/projects', this.projectId, 'boards', board.id]);
  }

  goBack() {
    this.router.navigate(['/dashboard']);
  }
}
