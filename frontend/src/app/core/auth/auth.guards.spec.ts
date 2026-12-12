import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { adminGuard, connecteGuard, visiteurGuard, voyageurGuard } from './auth.guards';
import { AuthService } from './auth.service';
import { jetonFactice, profilFactice } from './jeton-test';
import { ProfilDto } from './auth.models';

describe('guards', () => {
  const route = {} as ActivatedRouteSnapshot;
  const etat = { url: '/profil' } as RouterStateSnapshot;

  function preparer(profil: ProfilDto | null): void {
    localStorage.clear();
    if (profil) {
      localStorage.setItem('auth.jeton', jetonFactice());
      localStorage.setItem('auth.profil', JSON.stringify(profil));
    }
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    TestBed.inject(AuthService);
  }

  const executer = (guard: typeof connecteGuard) =>
    TestBed.runInInjectionContext(() => guard(route, etat)) as boolean | UrlTree;

  const url = (r: boolean | UrlTree) => (r instanceof UrlTree ? r.toString() : r);

  describe('connecteGuard', () => {
    it('laisse passer un utilisateur connecté', () => {
      preparer(profilFactice());
      expect(executer(connecteGuard)).toBe(true);
    });

    it('renvoie un visiteur vers la connexion avec la page de retour', () => {
      preparer(null);
      expect(url(executer(connecteGuard))).toBe('/connexion?retour=%2Fprofil');
    });
  });

  describe('voyageurGuard', () => {
    it('laisse passer un voyageur connecté', () => {
      preparer(profilFactice());
      expect(executer(voyageurGuard)).toBe(true);
    });

    it('renvoie un visiteur vers la connexion avec la page de retour', () => {
      preparer(null);
      expect(url(executer(voyageurGuard))).toBe('/connexion?retour=%2Fprofil');
    });

    it("renvoie l'administrateur à l'accueil", () => {
      preparer(profilFactice({ role: 'ADMIN' }));
      expect(url(executer(voyageurGuard))).toBe('/');
    });
  });

  describe('adminGuard', () => {
    it("laisse passer l'administrateur", () => {
      preparer(profilFactice({ role: 'ADMIN' }));
      expect(executer(adminGuard)).toBe(true);
    });

    it("renvoie un voyageur à l'accueil", () => {
      preparer(profilFactice());
      expect(url(executer(adminGuard))).toBe('/');
    });

    it('renvoie un visiteur vers la connexion', () => {
      preparer(null);
      expect(url(executer(adminGuard))).toContain('/connexion');
    });
  });

  describe('visiteurGuard', () => {
    it('laisse un visiteur accéder à la connexion', () => {
      preparer(null);
      expect(executer(visiteurGuard)).toBe(true);
    });

    it("renvoie un utilisateur connecté à l'accueil", () => {
      preparer(profilFactice());
      expect(url(executer(visiteurGuard))).toBe('/');
    });
  });
});
