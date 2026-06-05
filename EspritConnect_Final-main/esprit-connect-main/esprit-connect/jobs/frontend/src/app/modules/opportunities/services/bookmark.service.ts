import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface BookmarkDTO {
  id: number;
  userId: number;
  opportunityId: number;
  opportunityTitle: string;
  savedAt: string;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

@Injectable({ providedIn: 'root' })
export class BookmarkService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/me/bookmarks`;

  /** POST /me/bookmarks/{opportunityId} */
  add(opportunityId: number): Observable<BookmarkDTO> {
    return this.http.post<BookmarkDTO>(`${this.base}/${opportunityId}`, {});
  }

  /** DELETE /me/bookmarks/{opportunityId} */
  remove(opportunityId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${opportunityId}`);
  }

  /** GET /me/bookmarks */
  myBookmarks(page = 0, size = 20): Observable<Page<BookmarkDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<BookmarkDTO>>(this.base, { params });
  }
}
