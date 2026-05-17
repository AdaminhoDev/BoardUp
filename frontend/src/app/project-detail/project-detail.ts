import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ProjectService } from '../core/services/project.service';
import { AuthService } from '../core/services/auth.service';
import { BoardResponse, ProjectResponse } from '../core/models/project.models';

@Component({
  selector: 'app-project-detail',
  imports: [
    RouterLink,
    ReactiveFormsModule,
    MatButtonModule,
    MatIconModule,
    MatToolbarModule,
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
  private authService = inject(AuthService);
  private fb = inject(FormBuilder);

  readonly currentUser = this.authService.currentUser;

  projectId!: number;
  project: ProjectResponse | null = null;
  boards: BoardResponse[] = [];
  isLoading = true;

  showCreateForm = false;
  createForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
  });

  ngOnInit() {
    this.projectId = Number(this.route.snapshot.params['projectId']);
    this.loadData();
  }

  private loadData() {
    this.projectService.getProject(this.projectId)
      .subscribe(p => (this.project = p));

    this.projectService.getBoards(this.projectId)
      .subscribe({
        next:  boards => { this.boards = boards; this.isLoading = false; },
        error: ()     => { this.isLoading = false; },
      });
  }

  onCreateBoard() {
    if (this.createForm.invalid) return;
    this.projectService.createBoard(this.projectId, { name: this.createForm.value.name! })
      .subscribe(board => {
        this.boards = [...this.boards, board];
        this.showCreateForm = false;
        this.createForm.reset();
      });
  }

  openBoard(board: BoardResponse) {
    this.router.navigate(['/projects', this.projectId, 'boards', board.id]);
  }

  logout() {
    this.authService.logout();
  }

  goBack() {
    this.router.navigate(['/dashboard']);
  }
}
