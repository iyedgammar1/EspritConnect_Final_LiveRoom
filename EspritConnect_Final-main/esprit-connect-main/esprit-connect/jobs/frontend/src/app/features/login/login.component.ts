import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService, Role } from '../../core/auth/auth.service';

interface RoleOption {
  role: Role;
  label: string;
  description: string;
  icon: string;
  color: string;
}

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  userId = signal(1);

  readonly roles: RoleOption[] = [
    { role: 'STUDENT',   label: 'Étudiant',   description: 'Postuler à des offres, suivre mes candidatures', icon: 'mortarboard-fill', color: '#3b82f6' },
    { role: 'ALUMNI',    label: 'Alumni',     description: 'Postuler ET publier des offres', icon: 'briefcase-fill', color: '#8b5cf6' },
    { role: 'RECRUITER', label: 'Recruteur',  description: 'Publier des offres, gérer les candidatures reçues', icon: 'building-fill', color: '#10b981' },
    { role: 'ADMIN',     label: 'Administrateur', description: 'Vérifier les entreprises, modérer la plateforme', icon: 'shield-fill-check', color: '#e3000f' }
  ];

  loginAs(role: Role): void {
    const id = this.userId() || 1;
    const labels: Record<Role, string> = {
      STUDENT: 'Étudiant Demo', ALUMNI: 'Alumni Demo',
      RECRUITER: 'Recruteur Demo', ADMIN: 'Admin Demo'
    };
    this.auth.login({ id, role, displayName: labels[role] });
    this.router.navigate(['/jobs']);
  }
}
