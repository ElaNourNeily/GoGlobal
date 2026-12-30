import { Component, input } from '@angular/core';
import { iconPaths } from './resources';

@Component({
  selector: 'sf-icon',
  standalone: true,
  host: { '[class]': '"sf-icon"' },
  template: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path [attr.d]="path()"></path></svg>',
  styles: [':host{display:inline-flex;width:20px;height:20px;flex-shrink:0;align-items:center;justify-content:center}svg{width:100%;height:100%}'],
})
export class Icon {
  name = input<string>('info');
  path() { return iconPaths[this.name()] || iconPaths['info']; }
}

