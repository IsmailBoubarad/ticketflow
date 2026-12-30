import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { Api } from './api';
import { Assistant } from './assistant';

describe('Assistant', () => {
  const api = { ask: vi.fn(), forgetConversation: vi.fn(() => of(undefined)) };

  function openPanel() {
    TestBed.configureTestingModule({ providers: [{ provide: Api, useValue: api }] });
    const fixture = TestBed.createComponent(Assistant);
    fixture.componentInstance.open.set(true);
    return fixture;
  }

  it('displays the answer as plain text, never as HTML', async () => {
    api.ask.mockReturnValue(of({ answer: '<img src=x onerror=alert(1)>' }));
    const fixture = openPanel();
    fixture.componentInstance.draft.set('salut');
    fixture.componentInstance.send();
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('img')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('<img src=x');
  });

  it('explains a 429 and lets the user type again', () => {
    api.ask.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 429 })));
    const c = openPanel().componentInstance;
    c.draft.set('salut');
    c.send();
    expect(c.lines().at(-1)?.text).toContain('patientez');
    expect(c.busy()).toBe(false);
  });

  it('clears the screen and the server memory', () => {
    const c = openPanel().componentInstance;
    c.lines.set([{ from: 'me', text: 'x' }]);
    c.reset();
    expect(c.lines()).toEqual([]);
    expect(api.forgetConversation).toHaveBeenCalled();
  });
});
