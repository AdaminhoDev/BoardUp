import { Component, EventEmitter, inject, Input, Output } from '@angular/core';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ProjectResponse } from '../../core/models/project.models';

@Component({
  selector: 'app-project-card',
  imports: [MatCardModule, MatButtonModule, MatIconModule],
  templateUrl: './project-card.html',
  styleUrl: './project-card.scss',
})
export class ProjectCard {
  private router = inject(Router);

  @Input({ required: true }) project!: ProjectResponse;
  @Output() deleted = new EventEmitter<number>();

  openProject() {
    this.router.navigate(['/projects', this.project.id]);
  }

  onDelete(event: MouseEvent) {
    event.stopPropagation(); // évite de déclencher openProject() en même temps
    this.deleted.emit(this.project.id);
  }
}
