import { Component, input, signal } from '@angular/core';
import { DniOcultoPipe } from '../core/formato';

/** DNI oculto (••••5678) con un botón de ojo para mostrarlo u ocultarlo. */
@Component({
  selector: 'app-dni',
  imports: [DniOcultoPipe],
  template: `<span class="dni">{{ ver() ? dni() : (dni() | dniOculto) }}<button type="button" class="ojo" (click)="ver.set(!ver())"
    [title]="ver() ? 'Ocultar DNI' : 'Mostrar DNI'" [attr.aria-label]="ver() ? 'Ocultar DNI' : 'Mostrar DNI'">{{ ver() ? '🙈' : '👁' }}</button></span>`
})
export class Dni {
  readonly dni = input.required<string>();
  readonly ver = signal(false);
}
