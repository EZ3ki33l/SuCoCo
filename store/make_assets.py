"""Génère les visuels Play Store (icône 512, image de présentation 1024×500) et copie les captures.
Usage : python3 make_assets.py <dossier des captures brutes 1080×2160>  (depuis store/)"""
import shutil, sys
from PIL import Image, ImageDraw, ImageFont

RES = '../app/src/main/res/'
portrait = Image.open(RES + 'drawable-nodpi/coco_profil.png').convert('RGBA')

# Icône : même fond et même portrait que l'icône adaptative, plein carré (Google arrondit lui-même).
icon = Image.new('RGBA', (512, 512), '#F4B942')
p = portrait.resize((410, 410), Image.LANCZOS)
icon.alpha_composite(p, (51, 51))
icon.convert('RGB').save('icon-512.png')

# Image de présentation : fond crème, bulles rose/sarcelle comme l'écran d'accueil, titre Fredoka.
W, H = 1024, 500
fg = Image.new('RGBA', (W, H), '#F2F0EA')
d = ImageDraw.Draw(fg)
d.ellipse((-120, -160, 260, 220), fill='#DDEBEE')
d.ellipse((760, 260, 1160, 660), fill='#F5CBDA')
d.ellipse((420, -200, 640, 20), fill='#FBE3EC')
ring = Image.new('RGBA', (360, 360))
ImageDraw.Draw(ring).ellipse((0, 0, 359, 359), fill='#155B70')
# portrait rond bordé sarcelle
mask = Image.new('L', (336, 336), 0); ImageDraw.Draw(mask).ellipse((0, 0, 335, 335), fill=255)
face = Image.new('RGBA', (336, 336), '#FFE2B8'); face.alpha_composite(portrait.resize((336, 336), Image.LANCZOS))
ring.paste(face, (12, 12), mask)
ringmask = Image.new('L', (360, 360), 0); ImageDraw.Draw(ringmask).ellipse((0, 0, 359, 359), fill=255)
fg.paste(ring, (620, 70), ringmask)

font = ImageFont.truetype(RES + 'font/fredoka.ttf', 118)
try: font.set_variation_by_name('Bold')
except Exception: pass
sub = ImageFont.truetype(RES + 'font/fredoka.ttf', 38)
try: sub.set_variation_by_name('Medium')
except Exception: pass
d.text((60, 150), 'SudoCoco', font=font, fill='#FFA726', stroke_width=9, stroke_fill='#5B2A86')
d.text((64, 310), 'Le sudoku tout doux,', font=sub, fill='#1F1A24')
d.text((64, 358), 'de Facile à Impossible', font=sub, fill='#1F1A24')
fg.convert('RGB').save('feature-graphic-1024x500.png')

if len(sys.argv) > 1:
    src = sys.argv[1]
    for out, name in [('01-accueil', 'home'), ('02-grille', 'game2'), ('03-indice', 'hint2'), ('04-theme-couleurs', 'game_couleurs'),
                      ('05-theme-sombre', 'game_sombre'), ('06-regles', 'rules_couleurs'), ('07-reglages', 'settings')]:
        shutil.copy(f'{src}/{name}.png', f'screenshots/phone/{out}.png')
