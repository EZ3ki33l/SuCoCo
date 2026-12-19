"""Prépare les images de Coco pour l'appli à partir des originaux de design/ (détourage déjà fait : fond transparent).

Nettoyage : alpha quasi nul mis à 0 (poussière), quasi plein mis à 255 (les originaux plafonnent à 254),
et couleur des pixels de bord remplacée par celle du plein voisin (supprime les franges de l'ancien fond).
"""
import numpy as np
from PIL import Image

OUT = '../app/src/main/res/drawable-nodpi/'

def clean(im, defringe_below=250):
    a = np.array(im).astype(np.int32)
    alpha = a[:, :, 3]
    alpha[alpha < 12] = 0
    alpha[alpha >= 250] = 255
    rgb = a[:, :, :3]
    # Les pixels de bord reprennent la couleur du plein le plus proche (propagation sur 6 px).
    known = alpha >= defringe_below
    for _ in range(6):
        for dy, dx in [(-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (-1, 1), (1, -1), (1, 1)]:
            sh_known = np.roll(np.roll(known, dy, 0), dx, 1)
            sh_rgb = np.roll(np.roll(rgb, dy, 0), dx, 1)
            take = ~known & sh_known & (alpha > 0)
            rgb[take] = sh_rgb[take]
            known = known | take
    out = np.dstack([rgb, alpha]).astype(np.uint8)
    out[alpha == 0, :3] = 0
    return Image.fromarray(out, 'RGBA')

def bbox(im, thr=12):
    return Image.fromarray(np.array(im)[:, :, 3]).point(lambda v: 255 if v > thr else 0).getbbox()

# Portrait : carré centré sur le visage (cheveux entiers, épaules coupées), 512 px.
p = clean(Image.open('coco_portrait_3d_original.png').convert('RGBA'))
l, t, r, b = bbox(p)
side = r - l + 40                      # marge de 20 px de chaque côté
x0 = max(0, (l + r) // 2 - side // 2); y0 = max(0, t - 20)
p = p.crop((x0, y0, min(p.width, x0 + side), min(p.height, y0 + side)))
p = p.resize((512, int(512 * p.height / p.width)), Image.LANCZOS)
p.save(OUT + 'coco_profil.png', optimize=True)
print('profil', p.size)

# Victoire : Coco (x >= 944) et le trio qui applaudit (x < 920) ; colonnes vides entre les deux : x 920-944.
# Même échelle pour les deux (0,9) pour que les personnages gardent leurs proportions relatives.
g0 = clean(Image.open('coco_chibi_groupe_original.png').convert('RGBA'))

def cutout(box, name):
    g = g0.crop(box)
    g = g.crop(bbox(g))
    g = g.resize((int(g.width * 0.9), int(g.height * 0.9)), Image.LANCZOS)
    # Ombre au sol et voile sombre : coupés net en bas dans l'original ; on les retire (le fond de l'écran fera l'ombre).
    ga = np.array(g)
    ga[:, :, 3][ga[:, :, 3] < 40] = 0                                   # voile autour du personnage
    feet = np.where((ga[:, :, 3] >= 250).any(1))[0].max()               # dernière ligne pleine = semelles
    low = np.arange(ga.shape[0])[:, None] > feet - 60                   # zone des pieds
    ga[:, :, 3][low & (ga[:, :, 3] < 235)] = 0
    g = Image.fromarray(ga, 'RGBA'); g = g.crop(bbox(g))
    g.save(OUT + name, optimize=True)
    print(name, g.size)

cutout((944, 0, g0.width, g0.height), 'coco_victoire.png')
cutout((0, 0, 920, g0.height), 'coco_victoire_fans.png')
