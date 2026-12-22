/** Côté le plus long de la photo envoyée, en pixels. */
export const COTE_MAX = 1024;
const QUALITE_JPEG = 0.8;

/** Dimensions réduites en gardant les proportions ; une petite photo n'est jamais agrandie. */
export function dimensionsReduites(
  largeur: number,
  hauteur: number,
  max = COTE_MAX,
): { largeur: number; hauteur: number } {
  const echelle = Math.min(1, max / Math.max(largeur, hauteur));
  return {
    largeur: Math.max(1, Math.round(largeur * echelle)),
    hauteur: Math.max(1, Math.round(hauteur * echelle)),
  };
}

/**
 * Photo prête à l'envoi : redressée selon son orientation EXIF, réduite à 1024 px et convertie en JPEG.
 * Le passage par le canvas retire aussi les métadonnées (date, position, appareil).
 * Rejette si le navigateur ne sait pas lire le fichier (ex. HEIC hors Safari).
 */
export async function compresserImage(fichier: Blob): Promise<Blob> {
  const image = await createImageBitmap(fichier, { imageOrientation: 'from-image' });
  try {
    const { largeur, hauteur } = dimensionsReduites(image.width, image.height);
    const canvas = document.createElement('canvas');
    canvas.width = largeur;
    canvas.height = hauteur;
    const contexte = canvas.getContext('2d');
    if (!contexte) {
      throw new Error('Canvas indisponible');
    }
    // Le JPEG n'a pas de transparence : sans fond, un PNG transparent deviendrait noir.
    contexte.fillStyle = 'white';
    contexte.fillRect(0, 0, largeur, hauteur);
    contexte.imageSmoothingQuality = 'high';
    contexte.drawImage(image, 0, 0, largeur, hauteur);
    return await new Promise<Blob>((resolve, reject) =>
      canvas.toBlob(
        (b) => (b ? resolve(b) : reject(new Error('Conversion impossible'))),
        'image/jpeg',
        QUALITE_JPEG,
      ),
    );
  } finally {
    image.close();
  }
}
