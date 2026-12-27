import { DEVISES } from '../../core/auth/auth.models';
import {
  CategorieLieu,
  FILTRES_LIEUX,
  TYPES_ACTIVITE,
  libelleTypeActivite,
  natureLieu,
} from '../exploration/exploration.models';
import {
  ActiviteAdminDto,
  ElementContenu,
  EvenementAdminDto,
  LieuAdminDto,
  MonumentAdminDto,
  NumeroUrgenceAdminDto,
  PlatAdminDto,
  Ressource,
} from './admin.models';

export interface Option {
  valeur: string | number;
  libelle: string;
}

export interface Champ {
  cle: string;
  libelle: string;
  type: 'texte' | 'long' | 'nombre' | 'date' | 'choix' | 'ville' | 'partenaire' | 'lien' | 'tel';
  obligatoire?: boolean;
  max?: number;
  min?: number;
  plafond?: number;
  motif?: RegExp;
  erreurMotif?: string;
  aide?: string;
  options?: Option[];
  defaut?: string | number;
  /** Libellé de l'absence de valeur pour un choix facultatif. */
  vide?: string;
}

export interface TypeContenu {
  ressource: Ressource;
  libelle: string;
  singulier: string;
  icone: string;
  champs: Champ[];
  titre: (e: ElementContenu) => string;
  details: (e: ElementContenu) => string;
  /** Conséquences d'une suppression, rappelées avant de confirmer. */
  consequence?: string;
}

const LIEN = /^https?:\/\/[^\s/]+\S*$/i;
const ERREUR_LIEN = 'Saisissez une adresse commençant par http:// ou https://.';

const nom = (max = 150): Champ => ({ cle: 'nom', libelle: 'Nom', type: 'texte', obligatoire: true, max });
const titre: Champ = { cle: 'titre', libelle: 'Titre', type: 'texte', obligatoire: true, max: 150 };
const description: Champ = { cle: 'description', libelle: 'Description', type: 'long', max: 5000 };
const ville: Champ = { cle: 'villeId', libelle: 'Ville', type: 'ville', obligatoire: true };

const localisation: Champ[] = [
  { cle: 'adresse', libelle: 'Adresse', type: 'texte', max: 255 },
  { cle: 'latitude', libelle: 'Latitude', type: 'nombre', obligatoire: true, min: -90, plafond: 90 },
  { cle: 'longitude', libelle: 'Longitude', type: 'nombre', obligatoire: true, min: -180, plafond: 180 },
  {
    cle: 'horaires',
    libelle: 'Horaires',
    type: 'texte',
    max: 255,
    aide: 'Format OpenStreetMap, par exemple Mo-Su 09:00-18:00 ou 24/7.',
  },
];

const categories: Option[] = FILTRES_LIEUX.filter((f) => f.code && f.code !== 'MONUMENT').map((f) => ({
  valeur: f.code as CategorieLieu,
  libelle: natureLieu({ monument: false, categorie: f.code as CategorieLieu }).libelle,
}));

function jour(iso: string): string {
  const [a, m, j] = iso.split('-');
  return `${j}/${m}/${a}`;
}

function joindre(...parties: (string | null | undefined)[]): string {
  return parties.filter(Boolean).join(' · ');
}

const CONSEQUENCE_LIEU =
  'Il disparaîtra aussi des favoris des voyageurs. Un lieu qui a reçu des avis ne peut pas être supprimé.';

export const TYPES_CONTENU: TypeContenu[] = [
  {
    ressource: 'lieux',
    libelle: 'Lieux',
    singulier: 'lieu',
    icone: 'place',
    champs: [
      nom(),
      { cle: 'categorie', libelle: 'Catégorie', type: 'choix', obligatoire: true, options: categories },
      ville,
      ...localisation,
    ],
    titre: (e) => (e as LieuAdminDto).nom,
    details: (e) => {
      const l = e as LieuAdminDto;
      return joindre(natureLieu({ monument: false, categorie: l.categorie }).libelle, l.ville, l.adresse);
    },
    consequence: CONSEQUENCE_LIEU,
  },
  {
    ressource: 'monuments',
    libelle: 'Monuments',
    singulier: 'monument',
    icone: 'account_balance',
    champs: [
      nom(),
      ville,
      ...localisation,
      { cle: 'histoire', libelle: 'Histoire', type: 'long', max: 5000 },
      { cle: 'epoque', libelle: 'Époque', type: 'texte', max: 100 },
      { cle: 'styleArchitectural', libelle: 'Style architectural', type: 'texte', max: 100 },
      {
        cle: 'codeApiVision',
        libelle: 'Code de reconnaissance',
        type: 'texte',
        obligatoire: true,
        max: 50,
        motif: /^[A-Za-z0-9_]+$/,
        erreurMotif: 'Utilisez des lettres sans accent, des chiffres et _.',
        aide: 'Identifiant unique utilisé par la reconnaissance, par exemple KOUTOUBIA.',
      },
      {
        cle: 'nomAnglais',
        libelle: 'Nom anglais',
        type: 'texte',
        max: 150,
        aide: 'Aide la reconnaissance par photo ; il n’est pas affiché aux visiteurs.',
      },
    ],
    titre: (e) => (e as MonumentAdminDto).nom,
    details: (e) => {
      const m = e as MonumentAdminDto;
      return joindre(m.ville, m.epoque, m.codeApiVision);
    },
    consequence: CONSEQUENCE_LIEU,
  },
  {
    ressource: 'activites',
    libelle: 'Activités',
    singulier: 'activité',
    icone: 'local_activity',
    champs: [
      titre,
      {
        cle: 'type',
        libelle: 'Type',
        type: 'choix',
        obligatoire: true,
        options: TYPES_ACTIVITE.map((t) => ({ valeur: t.code, libelle: libelleTypeActivite(t.code) })),
      },
      ville,
      description,
      { cle: 'prix', libelle: 'Prix', type: 'nombre', obligatoire: true, min: 0, plafond: 1000000 },
      {
        cle: 'devise',
        libelle: 'Devise',
        type: 'choix',
        obligatoire: true,
        defaut: 'MAD',
        options: DEVISES.map((d) => ({ valeur: d, libelle: d })),
      },
      { cle: 'partenaireId', libelle: 'Partenaire', type: 'partenaire', obligatoire: true },
      {
        cle: 'lienReservation',
        libelle: 'Lien de réservation',
        type: 'lien',
        obligatoire: true,
        max: 255,
        motif: LIEN,
        erreurMotif: ERREUR_LIEN,
      },
    ],
    titre: (e) => (e as ActiviteAdminDto).titre,
    details: (e) => {
      const a = e as ActiviteAdminDto;
      return joindre(libelleTypeActivite(a.type), a.ville, a.partenaire, `${a.prix} ${a.devise}`);
    },
  },
  {
    ressource: 'evenements',
    libelle: 'Événements',
    singulier: 'événement',
    icone: 'event',
    champs: [
      titre,
      description,
      { cle: 'dateDebut', libelle: 'Date de début', type: 'date', obligatoire: true },
      { cle: 'dateFin', libelle: 'Date de fin', type: 'date' },
      { ...ville, obligatoire: false, vide: 'Aucune ville précise' },
    ],
    titre: (e) => (e as EvenementAdminDto).titre,
    details: (e) => {
      const ev = e as EvenementAdminDto;
      const periode =
        ev.dateFin && ev.dateFin !== ev.dateDebut
          ? `${jour(ev.dateDebut)} – ${jour(ev.dateFin)}`
          : jour(ev.dateDebut);
      return joindre(periode, ev.ville);
    },
  },
  {
    ressource: 'numeros-urgence',
    libelle: 'Urgences',
    singulier: 'numéro d’urgence',
    icone: 'emergency',
    champs: [
      { cle: 'service', libelle: 'Service', type: 'texte', obligatoire: true, max: 100 },
      {
        cle: 'numero',
        libelle: 'Numéro',
        type: 'tel',
        obligatoire: true,
        max: 20,
        motif: /^\+?[0-9][0-9 .-]*$/,
        erreurMotif: 'Saisissez un numéro de téléphone valide.',
      },
      { ...ville, obligatoire: false, vide: 'National (toutes les villes)' },
    ],
    titre: (e) => (e as NumeroUrgenceAdminDto).service,
    details: (e) => {
      const n = e as NumeroUrgenceAdminDto;
      return joindre(n.numero, n.ville ?? 'National');
    },
  },
  {
    ressource: 'plats',
    libelle: 'Plats',
    singulier: 'plat',
    icone: 'restaurant',
    champs: [
      nom(100),
      ville,
      description,
      {
        cle: 'imageUrl',
        libelle: 'Adresse de l’image',
        type: 'lien',
        max: 255,
        motif: LIEN,
        erreurMotif: ERREUR_LIEN,
      },
    ],
    titre: (e) => (e as PlatAdminDto).nom,
    details: (e) => {
      const p = e as PlatAdminDto;
      return joindre(p.ville, p.description);
    },
  },
];

export function typeContenu(ressource: string | null): TypeContenu | undefined {
  return TYPES_CONTENU.find((t) => t.ressource === ressource);
}
