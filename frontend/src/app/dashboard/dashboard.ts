import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AsyncPipe } from '@angular/common';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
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
    RouterLink,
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
  private router = inject(Router);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);

  projects$ = this.projectService.projects$;
  currentUser = this.authService.currentUser;
  showCreateForm = false;
  loading = false;

  searchControl = new FormControl('');

  createForm = this.fb.group({
    name: ['', [Validators.required, Validators.minLength(2)]],
    description: [''],
  });

  ngOnInit() {
    // URL query params → search field: keeps the field in sync on navigation and page load
    this.route.queryParams.pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(params => {
      const search = params['search'] ?? '';
      // emitEvent: false prevents triggering valueChanges and causing an infinite loop
      this.searchControl.setValue(search, { emitEvent: false });
      this.projectService.loadProjects(search || undefined).subscribe();
    });

    // Search field → URL after debounce; the URL change then triggers the block above
    this.searchControl.valueChanges.pipe(
      debounceTime(300),
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(value => {
      this.router.navigate([], {
        relativeTo: this.route,
        queryParams: { search: value?.trim() || null },
        queryParamsHandling: 'merge',
      });
    });
  }

  clearSearch() {
    this.searchControl.setValue('');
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
    this.projectService.deleteProject(id).subscribe();
  }

  logout() {
    this.authService.logout();
  }
}
