import { Component, input } from '@angular/core';

/** Ícono "?" que muestra una ayuda de una línea al pasar el mouse o tocarlo. */
@Component({
  selector: 'app-ayuda',
  template: `<span class="ayuda" tabindex="0" [attr.aria-label]="texto()">?<span class="ayuda-texto">{{ texto() }}</span></span>`
})
export class Ayuda {
  readonly texto = input.required<string>();
}
