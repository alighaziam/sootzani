import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { UserApiService } from './user-api.service';

describe('UserApiService', () => {
  let service: UserApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(UserApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('uses the existing BFF search route and server-side pagination contract', () => {
    service.search([{ key: 'username', operand: 'LIKE', value: 'ali' }], 2, 10).subscribe(result => {
      expect(result.total).toBe(31);
      expect(result.items).toHaveLength(1);
    });
    const request = http.expectOne(req => req.url === '/aa/api/users/search');
    expect(request.request.method).toBe('POST');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('10');
    expect(request.request.body).toEqual([{ key: 'username', operand: 'LIKE', value: 'ali' }]);
    request.flush({ items: [{ id: 'u-1', username: 'ali', email: 'a@example.test', status: 'ACTIVE', active: true }], total: 31, page: 2, size: 10 });
  });

  it('initializes CSRF through the existing session endpoint', () => {
    service.initializeCsrf().subscribe();
    const request = http.expectOne('/aa/api/csrf');
    expect(request.request.method).toBe('GET');
    request.flush(null);
  });
});
