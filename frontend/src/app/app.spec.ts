import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

function libellesNavigation(element: HTMLElement): string[] {
  return Array.from(element.querySelectorAll('nav .libelle')).map((e) => e.textContent?.trim() ?? '');
}

describe('App', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('affiche les cinq entrées de navigation avec Connexion pour un visiteur', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    expect(libellesNavigation(fixture.nativeElement)).toEqual([
      'Accueil',
      'Planifier',
      'Scanner',
      'Explorer',
      'Connexion',
    ]);
  });

  it('met le Scanner en avant au centre de la barre', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const entrees = (fixture.nativeElement as HTMLElement).querySelectorAll('nav .entree');
    expect(entrees[2].classList).toContain('principale');
  });
});
