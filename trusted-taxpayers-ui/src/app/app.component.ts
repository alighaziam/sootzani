import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { SearchCriterion, UserApiService, UserSearchResult, UserSummary } from './user-api.service';

@Component({
  selector: 'aa-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit {
  query = '';
  status = '';
  page = 0;
  size = 20;
  view: 'table' | 'cards' = 'table';
  users: UserSummary[] = [];
  total = 0;
  selectedUser: UserSummary | null = null;
  loading = false;
  message = '';
  messageType: 'error' | 'success' | '' = '';

  constructor(private readonly api: UserApiService) {}

  ngOnInit(): void {
    const params = new URLSearchParams(window.location.search);
    const requestedPage = Number(params.get('page'));
    const requestedSize = Number(params.get('size'));
    this.page = Number.isInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0;
    this.size = [10, 20, 50].includes(requestedSize) ? requestedSize : 20;
    this.query = params.get('q') ?? '';
    const requestedStatus = params.get('status') ?? '';
    this.status = ['ACTIVE', 'INACTIVE', 'PENDING'].includes(requestedStatus) ? requestedStatus : '';
    this.view = params.get('view') === 'cards' ? 'cards' : 'table';

    const userId = params.get('userId');
    if (userId) {
      this.api.findById(userId).subscribe({
        next: user => {
          this.selectedUser = user;
          this.updateUrl();
        },
        error: error => this.handleError(error)
      });
    } else {
      this.loadUsers();
    }
  }

  get pageCount(): number {
    return Math.max(1, Math.ceil(this.total / this.size));
  }

  get pages(): number[] {
    const last = this.pageCount - 1;
    const start = Math.max(0, Math.min(this.page - 2, last - 4));
    return Array.from({ length: Math.min(5, this.pageCount) }, (_, index) => start + index);
  }

  get pageSummary(): string {
    if (!this.total) return '۰ کاربر';
    const from = this.page * this.size + 1;
    const to = Math.min((this.page + 1) * this.size, this.total);
    return `${from.toLocaleString('fa-IR')} تا ${to.toLocaleString('fa-IR')} از ${this.total.toLocaleString('fa-IR')}`;
  }

  loadUsers(resetPage = false): void {
    if (resetPage) this.page = 0;
    this.selectedUser = null;
    this.loading = true;
    this.message = 'در حال دریافت اطلاعات کاربران…';
    this.messageType = '';
    this.api.initializeCsrf().subscribe({
      next: () => this.fetchUsers(),
      error: error => this.handleError(error)
    });
  }

  private fetchUsers(): void {
    this.api.search(this.criteria(), this.page, this.size).subscribe({
      next: (result: UserSearchResult) => {
        this.users = result.items ?? [];
        this.total = Number(result.total ?? 0);
        this.page = Number(result.page ?? this.page);
        this.size = Number(result.size ?? this.size);
        this.loading = false;
        this.message = this.users.length ? 'اطلاعات کاربران دریافت شد.' : 'کاربری با این مشخصات پیدا نشد.';
        this.messageType = this.users.length ? 'success' : '';
        this.updateUrl();
      },
      error: error => this.handleError(error)
    });
  }

  private criteria(): SearchCriterion[] {
    const filters: SearchCriterion[] = [];
    const value = this.query.trim();
    if (value) {
      filters.push({
        key: value.includes('@') ? 'email' : 'username',
        operand: 'LIKE',
        value
      });
    }
    if (this.status) filters.push({ key: 'status', operand: '=', value: this.status });
    return filters;
  }

  applyFilters(): void {
    this.loadUsers(true);
  }

  changePage(nextPage: number): void {
    if (nextPage < 0 || nextPage >= this.pageCount || nextPage === this.page) return;
    this.page = nextPage;
    this.loadUsers();
  }

  changeSize(value: string): void {
    this.size = Number(value);
    this.loadUsers(true);
  }

  setView(view: 'table' | 'cards'): void {
    this.view = view;
    this.updateUrl();
  }

  showDetails(user: UserSummary): void {
    this.api.findById(user.id).subscribe({
      next: detail => {
        this.selectedUser = detail;
        this.updateUrl();
      },
      error: error => this.handleError(error)
    });
  }

  backToList(): void {
    this.selectedUser = null;
    this.updateUrl();
  }

  statusLabel(value: string | null): string {
    const labels: Record<string, string> = {
      ACTIVE: 'فعال',
      INACTIVE: 'غیرفعال',
      PENDING: 'در انتظار'
    };
    return value ? (labels[value] ?? value) : 'نامشخص';
  }

  logout(): void {
    const cookie = document.cookie.split('; ').find(item => item.startsWith('XSRF-TOKEN='));
    const token = cookie ? decodeURIComponent(cookie.substring('XSRF-TOKEN='.length)) : '';
    const form = document.createElement('form');
    form.method = 'post';
    form.action = '/logout';
    const input = document.createElement('input');
    input.type = 'hidden';
    input.name = '_csrf';
    input.value = token;
    form.appendChild(input);
    document.body.appendChild(form);
    form.submit();
  }

  private handleError(error: unknown): void {
    this.loading = false;
    const response = error as HttpErrorResponse;
    if (response.status === 401) {
      this.message = 'نشست ورود معتبر نیست؛ دوباره وارد سامانه شوید.';
    } else if (response.status === 403) {
      this.message = 'احراز هویت انجام شده، اما مجوز ADMIN برای مدیریت کاربران وجود ندارد.';
    } else {
      this.message = 'ارتباط با سرویس کاربران برقرار نشد. وضعیت سرویس را بررسی کنید.';
    }
    this.messageType = 'error';
  }

  private updateUrl(): void {
    const url = new URL(window.location.href);
    const values: Record<string, string> = {
      page: String(this.page),
      size: String(this.size),
      view: this.view
    };
    if (this.query.trim()) values['q'] = this.query.trim();
    if (this.status) values['status'] = this.status;
    if (this.selectedUser) values['userId'] = this.selectedUser.id;
    url.search = '';
    Object.entries(values).forEach(([key, value]) => {
      if ((key === 'page' && value === '0') || (key === 'size' && value === '20') || (key === 'view' && value === 'table')) return;
      url.searchParams.set(key, value);
    });
    window.history.replaceState({}, '', url);
  }

  trackById(_index: number, user: UserSummary): string {
    return user.id;
  }
}
