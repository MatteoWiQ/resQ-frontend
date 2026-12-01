import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  ViewChild,
  inject,
  model,
  signal,
} from '@angular/core';
import { DecimalPipe } from '@angular/common';
import * as L from 'leaflet';
import { Subscription } from 'rxjs';

import { TranslatePipe } from '../../../core/i18n/translate.pipe';
import { TranslateService } from '../../../core/i18n/translate.service';
import {
  ErrorGeolocalizacion,
  GeolocalizacionService,
  MotivoFallaGeolocalizacion,
} from '../../../core/services/geolocalizacion.service';
import { CENTRO_CIUDAD, ZOOM_CIUDAD } from '../../constants/geo';

@Component({
  selector: 'app-selector-ubicacion',
  imports: [DecimalPipe, TranslatePipe],
  templateUrl: './selector-ubicacion.component.html',
  styleUrl: './selector-ubicacion.component.css',
})
export class SelectorUbicacionComponent implements AfterViewInit, OnDestroy {
  readonly latitud = model<number | null>(null);
  readonly longitud = model<number | null>(null);
  readonly obteniendo = signal(false);
  readonly error = signal('');

  @ViewChild('mapa') private mapaRef!: ElementRef<HTMLDivElement>;

  private readonly translate = inject(TranslateService);
  private readonly geolocalizacion = inject(GeolocalizacionService);

  private mapa?: L.Map;
  private marcador?: L.Marker;
  private solicitud?: Subscription;
  private observador?: ResizeObserver;

  ngAfterViewInit(): void {
    this.mapa = L.map(this.mapaRef.nativeElement, {
      center: CENTRO_CIUDAD,
      zoom: ZOOM_CIUDAD,
      scrollWheelZoom: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
      maxZoom: 19,
    }).addTo(this.mapa);

    this.mapa.on('click', (evento: L.LeafletMouseEvent) => {
      this.colocarMarcador(evento.latlng.lat, evento.latlng.lng);
    });

    if (this.latitud() != null && this.longitud() != null) {
      this.colocarMarcador(this.latitud() as number, this.longitud() as number, false);
    }

    if (typeof ResizeObserver !== 'undefined') {
      this.observador = new ResizeObserver(() => this.mapa?.invalidateSize());
      this.observador.observe(this.mapaRef.nativeElement);
    }
    requestAnimationFrame(() => this.mapa?.invalidateSize());
  }

  ngOnDestroy(): void {
    this.solicitud?.unsubscribe();
    this.observador?.disconnect();
    this.mapa?.remove();
  }

  quitar(): void {
    if (this.marcador) {
      this.mapa?.removeLayer(this.marcador);
      this.marcador = undefined;
    }
    this.error.set('');
    this.latitud.set(null);
    this.longitud.set(null);
  }

  usarMiUbicacion(): void {
    this.solicitud?.unsubscribe();
    this.error.set('');
    this.obteniendo.set(true);

    this.solicitud = this.geolocalizacion.obtenerPosicionActual().subscribe({
      next: (posicion) => {
        this.obteniendo.set(false);
        this.colocarMarcador(posicion.latitud, posicion.longitud);
      },
      error: (fallo) => {
        this.obteniendo.set(false);
        this.error.set(this.mensajeDeFalla(fallo));
      },
    });
  }

  mensajeDeFalla(fallo: unknown): string {
    const motivo: MotivoFallaGeolocalizacion =
      fallo instanceof ErrorGeolocalizacion ? fallo.motivo : 'ERROR_DESCONOCIDO';

    return this.translate.t(`reportes.nuevo.ubicacionError.${motivo}`);
  }

  private colocarMarcador(lat: number, lng: number, recentrar = true): void {
    if (!this.mapa) {
      return;
    }

    if (!this.marcador) {
      this.marcador = L.marker([lat, lng], {
        draggable: true,
        title: this.translate.t('shared.ubicacionSeleccionada'),
        icon: L.divIcon({
          className: 'resq-marker',
          html: '<span class="resq-marker__pin" style="background-color: #237a57; margin: 8px"></span>',
          iconSize: [44, 44],
          iconAnchor: [22, 36],
        }),
      }).addTo(this.mapa);

      this.marcador.on('dragend', () => {
        const posicion = this.marcador?.getLatLng();
        if (posicion) {
          this.emitir(posicion.lat, posicion.lng);
        }
      });
    } else {
      this.marcador.setLatLng([lat, lng]);
    }

    if (recentrar) {
      this.mapa.panTo([lat, lng]);
    }

    this.emitir(lat, lng);
  }

  private emitir(lat: number, lng: number): void {
    this.latitud.set(Number(lat.toFixed(6)));
    this.longitud.set(Number(lng.toFixed(6)));
  }
}
