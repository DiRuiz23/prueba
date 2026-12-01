import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ComercioService } from '../../core/services/comercio.service';
import { PagoServicioResponse } from '../../core/models/api.models';

@Component({
  selector: 'app-historial',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="page">
      <div class="page-head">
        <h1>Historial</h1>
        <button type="button" class="icon-btn" aria-label="Actualizar" [disabled]="cargando()" (click)="cargarHistorial(paginaActual())">
          <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-3-6.7L21 8"/><path d="M21 3v5h-5"/></svg>
        </button>
      </div>

      @if (cargando()) {
        <div class="center"><div class="spinner dark"></div></div>
      } @else if (errorMsg()) {
        <div class="alert alert-danger">
          {{ errorMsg() }}
          <div style="margin-top: 0.6rem;"><button type="button" class="btn btn-secondary" (click)="cargarHistorial(paginaActual())">Reintentar</button></div>
        </div>
      } @else if (operaciones().length === 0) {
        <div class="surface center"><span class="muted">Sin operaciones</span></div>
      } @else {
        <div class="list">
          @for (item of operaciones(); track item.idTransaccion + '-' + item.upc + '-' + item.fechaTransaccion) {
            <button type="button" class="item" (click)="detalleSeleccionado.set(item)">
              <span class="grow">
                <span class="title" style="display:block">{{ item.nombreProducto || ('Producto #' + (item.idProducto || '—')) }} · <span class="num">{{ item.telefonoReferencia }}</span></span>
                <span class="sub num" style="display:block">
                  {{ item.fechaTransaccion | date: 'dd MMM yyyy, HH:mm' }}
                  @if (item.upc) { · UPC {{ item.upc }} }
                </span>
              </span>
              <span class="end">
                <span class="amount" style="display:block">{{ item.montoDebitado | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}</span>
                <span [class]="'badge ' + claseBadge(item.estatus)">{{ etiquetaEstatus(item.estatus) }}</span>
              </span>
            </button>
          }
        </div>

        <div class="pager">
          <button type="button" class="btn btn-secondary" [disabled]="paginaActual() === 0" (click)="cargarHistorial(paginaActual() - 1)">Anterior</button>
          <span class="num">{{ paginaActual() + 1 }} / {{ totalPaginas() }}</span>
          <button type="button" class="btn btn-secondary" [disabled]="esUltimaPagina()" (click)="cargarHistorial(paginaActual() + 1)">Siguiente</button>
        </div>
      }
    </div>

    @if (detalleSeleccionado(); as det) {
      <div class="modal-backdrop" role="dialog" aria-modal="true" (click)="detalleSeleccionado.set(null)">
        <div class="modal" (click)="$event.stopPropagation()">
          <span [class]="'badge ' + claseBadge(det.estatus)">{{ etiquetaEstatus(det.estatus) }}</span>
          <div class="total num">{{ det.montoDebitado | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}</div>

          @if (det.estatus !== 'EXITOSA' && det.mensaje) {
            <div [class]="det.estatus === 'EN_PROCESO' ? 'alert alert-warning' : 'alert alert-danger'" style="margin-bottom: 0.9rem;">
              <strong>{{ det.estatus === 'EN_PROCESO' ? 'Estado:' : 'Motivo del rechazo:' }}</strong> {{ det.mensaje }}
            </div>
          }

          <dl class="dl">
            <div><dt>Fecha</dt><dd class="num">{{ det.fechaTransaccion | date: 'dd/MM/yyyy HH:mm:ss' }}</dd></div>
            @if (det.idTransaccion > 0) {
              <div><dt>Transacción</dt><dd class="num">#{{ det.idTransaccion }}</dd></div>
            }
            @if (det.nombreProducto) {
              <div><dt>Servicio</dt><dd>{{ det.nombreProducto }}</dd></div>
            }
            <div><dt>Producto</dt><dd class="num">#{{ det.idProducto }} / #{{ det.idServicio }}</dd></div>
            <div><dt>Cuenta</dt><dd class="num">•••• {{ det.numeroCuenta.slice(-4) }}</dd></div>
            <div><dt>Referencia</dt><dd class="num">{{ det.telefonoReferencia }}</dd></div>
            @if (det.numeroAutorizacion) {
              <div><dt>Autorización</dt><dd class="num">{{ det.numeroAutorizacion }}</dd></div>
            }
            @if (det.idTxGestoPago) {
              <div><dt>Folio</dt><dd class="num">{{ det.idTxGestoPago }}</dd></div>
            }
            <div><dt>UPC</dt><dd class="num">{{ det.upc || 'No generado' }}</dd></div>
            @if (det.saldoRestante !== undefined && det.saldoRestante !== null) {
              <div><dt>Saldo cuenta</dt><dd class="num">{{ det.saldoRestante | currency: 'MXN' : 'symbol-narrow' : '1.2-2' }}</dd></div>
            }
          </dl>
          @if (det.leyenda) {
            <div class="legend-box">
              <strong>Leyenda del producto</strong>
              <span>{{ det.leyenda }}</span>
            </div>
          }
          <div class="modal-actions">
            <button type="button" class="btn btn-secondary" (click)="descargarTicket(det)">Descargar ticket</button>
            <button type="button" class="btn btn-primary" (click)="detalleSeleccionado.set(null)">Cerrar</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .total { font-size: 1.75rem; font-weight: 700; margin: 0.6rem 0 0.4rem; }
    .legend-box { margin-top: 0.75rem; padding: 0.7rem 0.85rem; border-radius: var(--radius); background: #eff6ff; border: 1px solid #bfdbfe; color: #1e3a8a; font-size: 0.82rem; line-height: 1.4; display: grid; gap: 0.2rem; }
    .legend-box strong { font-size: 0.74rem; text-transform: uppercase; letter-spacing: 0.04em; }
  `]
})
export class HistorialComponent implements OnInit {
  private readonly comercioService = inject(ComercioService);

  readonly operaciones = signal<PagoServicioResponse[]>([]);
  readonly cargando = signal(false);
  readonly errorMsg = signal<string | null>(null);
  readonly paginaActual = signal(0);
  readonly totalPaginas = signal(1);
  readonly esUltimaPagina = signal(true);
  readonly detalleSeleccionado = signal<PagoServicioResponse | null>(null);

  ngOnInit(): void {
    this.cargarHistorial(0);
  }

  cargarHistorial(pagina: number): void {
    this.cargando.set(true);
    this.errorMsg.set(null);
    this.comercioService.obtenerHistorialExitoso(pagina, 10).subscribe({
      next: (page) => {
        const locales = pagina === 0 ? this.comercioService.obtenerTicketsLocales() : [];
        const remotos = page.content ?? [];
        const unicosLocales = locales.filter(
          (loc) => !remotos.some((r) => r.upc === loc.upc && r.fechaTransaccion === loc.fechaTransaccion)
        );
        this.operaciones.set([...unicosLocales, ...remotos]);
        this.paginaActual.set(page.number);
        this.totalPaginas.set(Math.max(1, page.totalPages));
        this.esUltimaPagina.set(page.last);
        this.cargando.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.cargando.set(false);
        const body = err.error as { mensaje?: string } | null;
        this.errorMsg.set(body?.mensaje || 'No fue posible consultar el historial.');
      }
    });
  }

  etiquetaEstatus(estatus?: string): string {
    if (estatus === 'EXITOSA') return 'Exitosa';
    if (estatus === 'EN_PROCESO') return 'En proceso';
    if (estatus === 'REVERSADA') return 'Reversada';
    if (estatus === 'RECHAZADA' || estatus === 'FALLIDA') return 'Rechazada';
    return estatus || 'Desconocido';
  }

  claseBadge(estatus?: string): string {
    if (estatus === 'EXITOSA') return 'badge-success';
    if (estatus === 'EN_PROCESO') return 'badge-warning';
    return 'badge-danger';
  }

  descargarTicket(det: PagoServicioResponse): void {
    this.comercioService.descargarTicketTxt(
      det,
      det.nombreProducto || `Producto #${det.idProducto || '—'}`,
      det.leyenda
    );
  }
}
