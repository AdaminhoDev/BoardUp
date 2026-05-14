import { Component, inject, OnInit } from '@angular/core';
import { AsyncPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AuthService } from '../core/services/auth.service';
import { ProjectService } from '../core/services/project.service';
import { ProjectCard } from './project-card/project-card';

@Component({
  selector: 'app-dashboard',
  imports: [
    AsyncPipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatIconModule,
    MatToolbarModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    ProjectCard,
  ],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  private authService = inject(AuthService);
  private projectService = inject(ProjectService);
  private fb = inject(FormBuilder);

  // projects$ est un Observable — le template s'y abonne via le pipe async
  projects$ = this.projectService.projects$;

  currentUser = this.authService.currentUser;
  showCreateForm = false;
  loading = false;

  createForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
    description: [''],
  });

  ngOnInit() {
    this.projectService.loadProjects().subscribe();
  }

  toggleCreateForm() {
    this.showCreateForm = !this.showCreateForm;
    if (!this.showCreateForm) {
      this.createForm.reset();
    }
  }

  onSubmitCreate() {
    if (this.createForm.invalid) return;

    this.loading = true;
    this.projectService.createProject({
      name: this.createForm.value.name!,
      description: this.createForm.value.description ?? undefined,
    }).subscribe({
      next: () => {
        this.showCreateForm = false;
        this.createForm.reset();
        this.loading = false;
      },
      error: () => { this.loading = false; },
    });
  }

  onDeleteProject(id: number) {
    // Le service met à jour le BehaviorSubject → la vue se rafraîchit automatiquement
    this.projectService.deleteProject(id).subscribe();
  }

  logout() {
    this.authService.logout();
  }
}
