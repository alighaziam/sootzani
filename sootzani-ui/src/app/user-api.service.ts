import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface UserSummary {
  id: string;
  username: string;
  email: string | null;
  status: string | null;
  active: boolean;
}

export interface SearchCriterion {
  key: string;
  operand: string;
  value: string;
}

export interface UserSearchResult {
  items: UserSummary[];
  total: number;
  page: number;
  size: number;
}

@Injectable({ providedIn: 'root' })
export class UserApiService {
  private readonly baseUrl = '/aa/api/users';

  constructor(private readonly http: HttpClient) {}

  initializeCsrf(): Observable<void> {
    return this.http.get<void>('/aa/api/csrf');
  }

  search(
    criteria: SearchCriterion[],
    page: number,
    size: number,
    sortBy = 'username',
    asc = true
  ): Observable<UserSearchResult> {
    const params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sortBy', sortBy)
      .set('asc', asc);
    return this.http.post<UserSearchResult>(`${this.baseUrl}/search`, criteria, { params });
  }

  findById(id: string): Observable<UserSummary> {
    return this.http.get<UserSummary>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }
}
