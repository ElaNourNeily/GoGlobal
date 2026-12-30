import { Injectable, inject } from '@angular/core';
import { AuthService } from './auth.service';

export type Row = Record<string, any>;
export interface Page { rows: Row[]; total: number; }

@Injectable({providedIn: 'root'})
export class ApiService {
  private auth = inject(AuthService);
  readonly baseUrl = 'http://localhost:8086/api/v1/';

  async request<T = any>(path: string, method = 'GET', data?: unknown): Promise<T> {
    if (path.startsWith('http') || path.startsWith('//')) throw new Error('Chemin API non autorisé.');
    const token = await this.auth.token();
    const headers: Record<string, string> = { Authorization: 'Bearer ' + token, Accept: 'application/json' };
    if (data !== undefined) headers['Content-Type'] = 'application/json';
    const response = await fetch(this.baseUrl + path.replace(/^\/+/, ''), {
      method, headers, body: data === undefined ? undefined : JSON.stringify(data),
    });
    const text = await response.text();
    let content: any = null;
    if (text) { try { content = JSON.parse(text); } catch { content = text; } }
    if (!response.ok) {
      const message = content?.detail || content?.message || content?.title ||
        (response.status === 503 ? 'Service indisponible. Vérifiez Eureka et le microservice.' :
         response.status === 403 ? 'Vous ne disposez pas des permissions nécessaires.' :
         response.status === 401 ? 'Session non valide. Reconnectez-vous.' : 'Une erreur est survenue.');
      throw new Error('HTTP ' + response.status + ' · ' + message);
    }
    return content as T;
  }

  page(data: any): Page {
    if (Array.isArray(data)) return { rows: data, total: data.length };
    if (!data || typeof data !== 'object') return { rows: [], total: 0 };
    const rows = data.content || data.items || data.data || data.results || [];
    const arr = Array.isArray(rows) ? rows : [];
    return {rows: arr, total: Number(data.totalElements ?? data.total ?? data.totalCount ?? arr.length)};
  }

  async list(path: string): Promise<Page> {
    return this.page(await this.request(path));
  }
}

