import { Component, inject, signal, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { BookmarkDTO, BookmarkService, Page } from '../../services/bookmark.service';

@Component({
  selector: 'app-my-bookmarks',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './my-bookmarks.component.html',
  styleUrl: './my-bookmarks.component.scss'
})
export class MyBookmarksComponent implements OnInit {
  private readonly service = inject(BookmarkService);

  page = signal<Page<BookmarkDTO> | null>(null);
  loading = signal(false);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.service.myBookmarks().subscribe({
      next: p => { this.page.set(p); this.loading.set(false); },
      error: e => { this.loading.set(false); console.error(e); }
    });
  }

  remove(opportunityId: number): void {
    this.service.remove(opportunityId).subscribe({
      next: () => this.load()
    });
  }
}
