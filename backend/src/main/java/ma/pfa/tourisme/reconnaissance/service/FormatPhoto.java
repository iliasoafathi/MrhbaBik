package ma.pfa.tourisme.reconnaissance.service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;

/** Contrôle du fichier reçu (ENF-09) d'après son contenu, et non d'après le type annoncé par le client. */
final class FormatPhoto {

    static final int TAILLE_MAX = 5 * 1024 * 1024;

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private FormatPhoto() {
    }

    static void verifier(byte[] photo) {
        if (photo.length == 0) {
            throw new RequeteInvalideException("La photo est vide.");
        }
        if (photo.length > TAILLE_MAX) {
            throw new RequeteInvalideException("La photo dépasse 5 Mo.");
        }
        boolean accepte = contient(photo, 0, JPEG) || contient(photo, 0, PNG)
                || contient(photo, 0, RIFF) && contient(photo, 8, WEBP);
        if (!accepte) {
            throw new RequeteInvalideException("Format de photo non pris en charge : utilisez JPEG, PNG ou WebP.");
        }
    }

    private static boolean contient(byte[] photo, int debut, byte[] signature) {
        int fin = debut + signature.length;
        return photo.length >= fin && Arrays.equals(photo, debut, fin, signature, 0, signature.length);
    }
}
