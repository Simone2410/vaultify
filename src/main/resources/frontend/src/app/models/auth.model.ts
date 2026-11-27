// Rispecchiano i JSON del backend (UserDTO e le sue classi annidate)

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  confirmPassword: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface TokenResponse {
  token: string;
  tokenType: string;
  expiresInSeconds: number;
  username: string;
}

export interface User {
  id: number;
  username: string;
  email: string;
  createdAt: string;
}
