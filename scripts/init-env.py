"""Crée les secrets locaux sans écraser un fichier existant."""
from pathlib import Path
import secrets
import bcrypt

root = Path(__file__).resolve().parents[1]
env = root / '.env'
if env.exists():
    raise SystemExit('.env existe déjà : aucun secret modifié.')
password = secrets.token_urlsafe(15)
values = {
    'MYSQL_ROOT_PASSWORD': secrets.token_hex(24),
    'MYSQL_PASSWORD': secrets.token_hex(24),
    'MYSQL_USER': 'orders_app',
    'DEMO_USERNAME': 'admin',
    'DEMO_PASSWORD_HASH': bcrypt.hashpw(password.encode(), bcrypt.gensalt(12)).decode(),
    'APP_PROFILE': 'default',
}
env.write_text('\n'.join(f"{key}='{value}'" for key, value in values.items()) + '\n', encoding='utf-8')
(root / '.local').mkdir(exist_ok=True)
(root / '.local/demo-password.txt').write_text(password, encoding='utf-8')
print('Secrets créés dans .env (ignoré par Git). Utilisateur : admin.')
print('Mot de passe de démonstration : .local/demo-password.txt (ignoré par Git).')
