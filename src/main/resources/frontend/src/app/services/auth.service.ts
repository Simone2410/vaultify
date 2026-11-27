import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { LoginRequest, RegisterRequest, TokenResponse, User } from '../models/auth.model';

const API_URL = 'http://localhost:8080/api/auth';
const TOKEN_KEY = 'vaultify_token';

// Unico punto del frontend che parla con AuthResource del backend
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);

  register(data: RegisterRequest): Observable<{ messaggio: string }> {
    return this.http.post<{ messaggio: string }>(`${API_URL}/register`, data);
  }

  // Dopo il login il token viene salvato: resta anche se ricarichi la pagina
  login(data: LoginRequest): Observable<TokenResponse> {
    return this.http.post<TokenResponse>(`${API_URL}/login`, data).pipe(
      tap(risposta => localStorage.setItem(TOKEN_KEY, risposta.token))
    );
  }

  me(): Observable<User> {
    return this.http.get<User>(`${API_URL}/me`);
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  isLoggedIn(): boolean {
    return this.getToken() !== null;
  }
}
