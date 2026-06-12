import os
from yt_dlp import YoutubeDL

def baixar(link, pasta_destino):
    if not os.path.exists(pasta_destino):
        os.makedirs(pasta_destino, exist_ok=True)

    ydl_opts = {
        'format': 'm4a/bestaudio/best',
        'outtmpl': os.path.join(pasta_destino, '%(title)s.%(ext)s'),
        'quiet': True,
        'no_warnings': True,

        # PARÂMETROS CRÍTICOS PARA EVITAR O SIGSEGV NO ANDROID:
        'external_downloader': None,     # Impede o uso de downloaders externos nativos (como aria2c)
        'extract_flat': False,           # Garante processamento em thread única interna
        'usenetrc': False,               # Desativa leitura de arquivos de sistema de credenciais
        'prefer_insecure': False,        # Evita chamadas de rede fora do padrão seguro do Python
    }

    try:
        # Configura as variáveis de ambiente para o yt-dlp não buscar binários externos do sistema
        os.environ["PATH"] = pasta_destino

        with YoutubeDL(ydl_opts) as ydl:
            info = ydl.extract_info(link, download=True)
            caminho_completo = ydl.prepare_filename(info)

            if caminho_completo.endswith('.NA'):
                novo_caminho = caminho_completo.replace('.NA', '.m4a')
                if os.path.exists(caminho_completo):
                    os.rename(caminho_completo, novo_caminho)
                    caminho_completo = novo_caminho

            return os.path.basename(caminho_completo)

    except Exception as e:
        return f"ERRO_PYTHON: {str(e)}"
