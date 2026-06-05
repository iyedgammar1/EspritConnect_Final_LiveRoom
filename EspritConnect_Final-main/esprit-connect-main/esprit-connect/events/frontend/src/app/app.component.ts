import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, RouterOutlet } from '@angular/router';
import { EvenementService } from './services/evenement.service';
import { ModuleNavigationService } from './services/module-navigation.service';
import { EventNotification } from './models/evenement.model';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterModule, CommonModule],
  template: `
    <div class="ec-read-progress"></div>

    <nav class="ec-navbar d-flex align-items-center px-3 px-md-4 gap-3">
      <a class="nav-brand me-2" routerLink="/events">
        <img src="assets/logo.png" alt="Esprit" style="height:36px;width:auto;object-fit:contain" />
      </a>

      <div class="flex-grow-1"></div>

      <button class="btn-dark-toggle" (click)="toggleDark()" [title]="isDark ? 'Mode clair' : 'Mode sombre'">
        <i class="bi" [ngClass]="isDark ? 'bi-sun-fill' : 'bi-moon-stars-fill'"></i>
      </button>

      <div class="event-notification-wrap" *ngIf="nav.isLoggedIn()">
        <button type="button" class="event-bell" [class.open]="showNotifications" [class.has-unread]="unreadCount > 0" title="Notifications" (click)="toggleNotifications($event)">
          <i class="bi bi-bell-fill"></i>
          <span class="event-bell-badge" *ngIf="unreadCount > 0">{{ unreadCount > 9 ? '9+' : unreadCount }}</span>
        </button>

        <div class="event-notification-menu" *ngIf="showNotifications">
          <div class="event-notification-head">
            <strong>Notifications</strong>
            <div class="event-notification-head-actions">
              <button type="button" (click)="markNotificationsRead()" title="Marquer comme lu" *ngIf="unreadCount > 0">
                <i class="bi bi-check2-all"></i>
              </button>
              <button type="button" (click)="deleteAllNotifications()" title="Supprimer toutes les notifications" *ngIf="notifications.length > 0">
                <i class="bi bi-trash3"></i>
              </button>
              <button type="button" (click)="refreshNotifications()" title="Actualiser">
                <i class="bi bi-arrow-clockwise"></i>
              </button>
            </div>
          </div>
          <div class="event-notification-empty" *ngIf="notificationLoading">Chargement...</div>
          <div class="event-notification-empty error" *ngIf="notificationError">{{ notificationError }}</div>
          <div class="event-notification-empty" *ngIf="!notificationLoading && notifications.length === 0">Aucune notification.</div>
          <div class="event-notification-row" *ngFor="let notification of notifications">
            <a class="event-notification-item"
               [routerLink]="notification.eventId ? ['/events', notification.eventId] : ['/events']"
               (click)="showNotifications = false">
              <span class="event-notification-dot" [class.read]="notification.readNotification"></span>
              <span>
                <strong>{{ notification.title }}</strong>
                <small>{{ notification.message }}</small>
              </span>
            </a>
            <button type="button" class="event-notification-delete" title="Supprimer" (click)="deleteNotification(notification, $event)">
              <i class="bi bi-trash3"></i>
            </button>
          </div>
        </div>
      </div>

      <div class="d-flex align-items-center gap-2" *ngIf="nav.isLoggedIn()">
        <a href="javascript:void(0)" style="text-decoration:none;display:flex;align-items:center;gap:8px" (click)="nav.goSocial('/profile')">
          <div class="ec-avatar ec-avatar-md" [ngClass]="nav.avatarClass()">
            {{ nav.avatarInitial() }}
          </div>
          <div class="d-none d-md-flex flex-column lh-1">
            <span class="nav-username">{{ nav.displayName() }}</span>
            <span class="nav-role-badge mt-1">{{ nav.role() }}</span>
          </div>
        </a>
        <button class="btn-logout" (click)="nav.logout()">
          <i class="bi bi-box-arrow-right"></i>
          <span class="d-none d-lg-inline">Déconnexion</span>
        </button>
      </div>
    </nav>

    <div class="event-accepted-toast-list" *ngIf="acceptedNotifications.length > 0">
      <div class="event-accepted-toast" *ngFor="let notification of acceptedNotifications">
        <i class="bi bi-check-circle-fill"></i>
        <span>{{ notification.message }}</span>
        <a [routerLink]="notification.eventId ? ['/events', notification.eventId] : ['/events']">Voir</a>
        <button type="button" (click)="dismissAcceptedToast(notification, $event)" title="Fermer">
          <i class="bi bi-x-lg"></i>
        </button>
      </div>
    </div>

    <main>
      <router-outlet></router-outlet>
    </main>
  `,
  styles: [`
    .ec-read-progress { position:fixed; top:0; left:0; height:3px; width:0; background:#ED1C24; z-index:300; }
    .ec-navbar { background:#fff; box-shadow:0 1px 0 #e2e8f0; height:60px; position:sticky; top:0; z-index:200; }
    .nav-brand { font-size:1.05rem; font-weight:700; color:#1e293b; text-decoration:none; display:flex; align-items:center; gap:10px; }
    .nav-username { font-size:0.875rem; font-weight:600; color:#1e293b; }
    .nav-role-badge {
      font-size:0.65rem; font-weight:600;
      background:#FFF5F5; color:#ED1C24;
      padding:2px 7px; border-radius:4px; text-transform:uppercase; letter-spacing:0.04em;
    }
    .btn-logout {
      background:transparent; border:1px solid #e2e8f0; border-radius:8px;
      padding:5px 12px; color:#64748b; font-size:0.85rem; cursor:pointer;
      transition:all 0.15s; display:flex; align-items:center; gap:6px;
    }
    .btn-logout i { font-size:16px; }
    .btn-logout:hover { background:#fee2e2; color:#ef4444; border-color:#fecaca; }
    .btn-dark-toggle,
    .event-bell {
      width:42px; height:42px; border:0; border-radius:50%;
      display:flex; align-items:center; justify-content:center;
      background:#f1f5f9; color:#475569; cursor:pointer;
      transition:background .15s, color .15s;
      position:relative;
    }
    .btn-dark-toggle { background:transparent; width:34px; height:34px; }
    body.dark .btn-dark-toggle { color:rgba(255,255,255,0.50); }
    body.dark .btn-dark-toggle:hover { background:rgba(255,255,255,0.08); color:#fbbf24; }
    .btn-dark-toggle:hover,
    .event-bell:hover { background:#e2e8f0; color:#1e293b; }
    .event-bell.open,
    .event-bell.has-unread { background:#fee2e2; color:#ED1C24; }
    .btn-dark-toggle i,
    .event-bell i { font-size:1rem; line-height:1; }
    .event-notification-wrap { position:relative; }
    .event-bell-badge {
      position:absolute; top:-3px; right:-2px;
      min-width:18px; height:18px; padding:0 5px;
      border-radius:999px; background:#ED1C24; color:#fff;
      font-size:0.68rem; font-weight:800; line-height:18px;
      border:2px solid #fff;
    }
    .event-notification-menu {
      position:absolute; top:50px; right:0;
      width:min(360px, calc(100vw - 24px));
      max-height:420px; overflow:auto;
      background:#fff; border:1px solid #e2e8f0; border-radius:8px;
      box-shadow:0 14px 34px rgba(15,23,42,0.16);
      z-index:500; padding:8px;
    }
    .event-notification-head {
      display:flex; align-items:center; justify-content:space-between;
      padding:8px 8px 10px; color:#0f172a;
    }
    .event-notification-head-actions {
      display:flex; align-items:center; gap:6px;
    }
    .event-notification-head button {
      width:30px; height:30px; border:0; border-radius:50%;
      background:#f1f5f9; color:#475569; cursor:pointer;
    }
    .event-notification-empty {
      padding:14px 10px; color:#64748b; font-size:0.84rem;
    }
    .event-notification-empty.error { color:#dc2626; }
    .event-notification-row {
      display:grid; grid-template-columns:minmax(0,1fr) 34px;
      align-items:stretch; border-radius:8px;
    }
    .event-notification-row:hover { background:#f8fafc; }
    .event-notification-item {
      display:grid; grid-template-columns:10px minmax(0,1fr);
      gap:9px; padding:10px 8px; border-radius:8px;
      text-decoration:none; color:#334155;
    }
    .event-notification-item strong {
      display:block; font-size:0.84rem; color:#0f172a; margin-bottom:3px;
    }
    .event-notification-item small {
      display:block; color:#64748b; font-size:0.76rem; line-height:1.35;
    }
    .event-notification-dot {
      width:8px; height:8px; border-radius:50%;
      background:#ED1C24; margin-top:5px;
    }
    .event-notification-dot.read { background:#cbd5e1; }
    .event-notification-delete {
      width:30px; height:30px; align-self:center; justify-self:center;
      border:0; border-radius:50%; background:transparent; color:#94a3b8;
      cursor:pointer; display:inline-flex; align-items:center; justify-content:center;
      transition:background .15s, color .15s;
    }
    .event-notification-delete:hover { background:#fee2e2; color:#ED1C24; }
    .event-accepted-toast-list {
      position:sticky; top:60px; z-index:180;
      display:grid; gap:1px;
    }
    .event-accepted-toast {
      display:flex; align-items:center; gap:10px;
      background:#ecfdf5; color:#065f46;
      border-bottom:1px solid #a7f3d0;
      padding:10px 24px; font-size:0.9rem; font-weight:600;
    }
    .event-accepted-toast i { color:#10b981; }
    .event-accepted-toast a {
      margin-left:auto; color:#047857; font-weight:800;
      text-decoration:none;
    }
    .event-accepted-toast button {
      width:28px; height:28px; border:0; border-radius:50%;
      background:rgba(16,185,129,0.12); color:#047857; cursor:pointer;
      display:inline-flex; align-items:center; justify-content:center;
    }
    body.dark .event-notification-menu {
      background:#161D2F; border-color:rgba(255,255,255,0.08);
      box-shadow:0 14px 34px rgba(0,0,0,0.32);
    }
    body.dark .event-notification-head,
    body.dark .event-notification-item strong { color:rgba(255,255,255,0.90); }
    body.dark .event-notification-item:hover,
    body.dark .event-notification-row:hover,
    body.dark .event-notification-head button { background:rgba(255,255,255,0.06); }
    body.dark .event-notification-delete { color:rgba(255,255,255,0.45); }
    body.dark .event-notification-delete:hover { background:rgba(237,28,36,0.16); color:#fb7185; }
    body.dark .event-notification-empty,
    body.dark .event-notification-item,
    body.dark .event-notification-item small { color:rgba(255,255,255,0.62); }
    body.dark .event-accepted-toast {
      background:#052e24; color:#a7f3d0; border-bottom-color:rgba(167,243,208,0.18);
    }
  `]
})
export class AppComponent implements OnInit, OnDestroy {
  isDark = false;
  showNotifications = false;
  notificationLoading = false;
  notificationError = '';
  notifications: EventNotification[] = [];
  acceptedNotifications: EventNotification[] = [];
  unreadCount = 0;
  private notificationTimer: ReturnType<typeof setInterval> | null = null;

  constructor(public nav: ModuleNavigationService, private evenementService: EvenementService) {}

  ngOnInit(): void {
    this.nav.initFromUrlParams();
    this.isDark = localStorage.getItem('esp_dark') === '1';
    document.body.classList.toggle('dark', this.isDark);
    this.refreshNotifications();
    this.notificationTimer = setInterval(() => this.refreshNotifications(), 30000);
  }

  ngOnDestroy(): void {
    if (this.notificationTimer) {
      clearInterval(this.notificationTimer);
    }
  }

  toggleDark(): void {
    this.isDark = !this.isDark;
    document.body.classList.toggle('dark', this.isDark);
    localStorage.setItem('esp_dark', this.isDark ? '1' : '0');
  }

  toggleNotifications(event?: MouseEvent): void {
    event?.stopPropagation();
    this.showNotifications = !this.showNotifications;
    if (this.showNotifications) {
      this.refreshNotifications();
    }
  }

  refreshNotifications(): void {
    if (!this.nav.isLoggedIn()) {
      return;
    }

    const userId = this.nav.userId();
    const email = this.nav.email();
    if (userId === null && !email) {
      return;
    }

    this.notificationLoading = true;
    this.notificationError = '';
    this.evenementService.getEventNotifications(userId, email).subscribe({
      next: (notifications) => {
        this.notifications = notifications;
        this.notificationLoading = false;
        this.unreadCount = notifications.filter(notification => !notification.readNotification).length;
        this.acceptedNotifications = notifications.filter(notification =>
          (notification.type === 'EVENT_APPROVED' || notification.type === 'PARTICIPATION_APPROVED')
          && !notification.readNotification
        );
      },
      error: () => {
        this.notificationLoading = false;
        this.notificationError = 'Notifications indisponibles.';
      }
    });
  }

  markNotificationsRead(): void {
    const userId = this.nav.userId();
    const email = this.nav.email();
    if (userId === null && !email) {
      return;
    }

    this.evenementService.markEventNotificationsRead(userId, email).subscribe({
      next: () => {
        this.notifications = this.notifications.map(notification => ({
          ...notification,
          readNotification: true
        }));
        this.unreadCount = 0;
        this.acceptedNotifications = [];
      },
      error: () => this.notificationError = 'Impossible de marquer les notifications comme lues.'
    });
  }

  deleteNotification(notification: EventNotification, event?: MouseEvent): void {
    event?.stopPropagation();
    event?.preventDefault();

    if (!notification.id) {
      this.removeNotificationFromUi(notification);
      return;
    }

    this.evenementService.deleteEventNotification(notification.id).subscribe({
      next: () => this.removeNotificationFromUi(notification),
      error: () => this.notificationError = 'Impossible de supprimer cette notification.'
    });
  }

  deleteAllNotifications(): void {
    const userId = this.nav.userId();
    const email = this.nav.email();
    if (userId === null && !email) {
      return;
    }

    this.evenementService.deleteEventNotifications(userId, email).subscribe({
      next: () => {
        this.notifications = [];
        this.acceptedNotifications = [];
        this.unreadCount = 0;
      },
      error: () => this.notificationError = 'Impossible de supprimer les notifications.'
    });
  }

  dismissAcceptedToast(notification: EventNotification, event?: MouseEvent): void {
    this.deleteNotification(notification, event);
  }

  private removeNotificationFromUi(notification: EventNotification): void {
    this.notifications = this.notifications.filter(item =>
      item.id !== notification.id || (!item.id && item !== notification)
    );
    this.acceptedNotifications = this.acceptedNotifications.filter(item =>
      item.id !== notification.id || (!item.id && item !== notification)
    );
    this.unreadCount = this.notifications.filter(item => !item.readNotification).length;
  }
}
