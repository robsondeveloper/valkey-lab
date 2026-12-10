import {
  HttpContextToken,
  HttpErrorResponse,
  HttpInterceptorFn,
  HttpResponse,
} from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { mensagemDeErro } from '../util/erros';
import { TerminalStore } from './terminal-store';

/**
 * Marque uma requisição com este token para que ela NÃO apareça no terminal
 * (ex.: o ping periódico do status e os auto-refresh de contagem regressiva).
 */
export const SILENCIOSO = new HttpContextToken<boolean>(() => false);

interface ComEnvelope {
  comandos: string[];
  duracaoMs?: number;
}

function temEnvelope(corpo: unknown): corpo is ComEnvelope {
  return (
    typeof corpo === 'object' &&
    corpo !== null &&
    Array.isArray((corpo as { comandos?: unknown }).comandos)
  );
}

/**
 * Interceptor central: toda resposta da API que traz o envelope `Resultado`
 * (com `comandos` e `duracaoMs`) é registrada no terminal. Assim nenhuma página
 * precisa lembrar de alimentar o terminal manualmente.
 */
export const terminalInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.context.get(SILENCIOSO) || !req.url.startsWith('/api')) {
    return next(req);
  }
  const terminal = inject(TerminalStore);
  const base = { metodo: req.method, url: req.urlWithParams, origem: 'http' as const };

  return next(req).pipe(
    tap({
      next: (evento) => {
        if (evento instanceof HttpResponse && temEnvelope(evento.body)) {
          terminal.registrar({
            ...base,
            status: evento.status,
            comandos: evento.body.comandos,
            duracaoMs: evento.body.duracaoMs ?? null,
            erro: null,
          });
        }
      },
      error: (erro: unknown) => {
        if (erro instanceof HttpErrorResponse) {
          const corpo: unknown = erro.error;
          terminal.registrar({
            ...base,
            status: erro.status || null,
            comandos: temEnvelope(corpo) ? corpo.comandos : [],
            duracaoMs: temEnvelope(corpo) ? (corpo.duracaoMs ?? null) : null,
            // 429 do rate limit traz o envelope: não é "erro" do lab, é a resposta esperada.
            erro: temEnvelope(corpo) ? null : mensagemDeErro(erro),
          });
        }
      },
    }),
  );
};
