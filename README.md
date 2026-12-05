# Calculadora de Horas Extras

Site para calcular horas extras 50% e 100%, com relatório mensal por pessoa.

- Segunda a sexta, dentro da jornada (padrão 07:00–16:48): 100%.
- Segunda a sexta, fora da jornada (inclusive antes das 07:00): 50%. Sábado, domingo e feriados: 100% (configurável).
- Lançamentos com data/hora de início e fim, inclusive viagens de vários dias.
- Relatório mensal por pessoa, com download em planilha (CSV para Excel).
- Login por e-mail/senha ou Google (Supabase). Grupos de motoristas com permissões por usuário, garantidas no banco (Row Level Security).
- Política de Privacidade (`privacidade.html`), Termos de Uso (`termos.html`) e exclusão de conta pelo próprio app.

## Publicar no GitHub Pages

Settings → Pages → Source: **Deploy from a branch** → Branch: **main** / **(root)** → Save.

## Supabase

Depois de publicar, em Authentication → URL Configuration coloque a URL do site em **Site URL** e em **Redirect URLs**, para os links de confirmação e de nova senha voltarem para o site.

## App de celular

- **Qualquer celular:** abra o site e use "Instalar app" (Android/Chrome) ou Compartilhar → "Adicionar à Tela de Início" (iPhone).
- **APK Android:** gerado automaticamente pelo GitHub Actions a cada mudança em `android/`. Baixe em Releases → `HorasExtras.apk`.
