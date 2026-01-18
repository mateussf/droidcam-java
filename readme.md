# 📱 DroidCam Java - Streamer Pro

Um projeto de câmera IP de baixa latência desenvolvido em Java para Android, que transforma seu celular em uma webcam profissional para o OBS Studio.

> **Nota de Estudo:** Este projeto foi desenvolvido na modalidade **"Vibe Coding"**, com o objetivo de explorar conceitos de processamento de imagem em tempo real, gerenciamento de threads no Android e protocolos de streaming via HTTP (MJPEG).
>
> Desenvolvido por: [mateussf](https://github.com/mateussf)

---

## 🚀 Funcionalidades

* **Streaming Colorido:** Conversão precisa de planos YUV420 para JPEG (NV21).
* **Baixa Latência:** Uso de `PipedOutputStream` para transmissão imediata de frames.
* **Compatibilidade Total:** Funciona em qualquer navegador e no OBS Studio.
* **Auto-Ajuste:** Rotação e correção de orientação via software/OBS.

---

## 🛠️ Pré-requisitos

* **Android Studio** Ladybug ou superior.
* **Java JDK 17** ou superior.
* **Dispositivo Android** físico (o streaming funciona melhor em hardware real).
* **Cabo USB** e Depuração USB ativada no celular.

---

## 📥 Passo a Passo: Do Clone à Instalação

### 1. Clonar o Repositório
Abra o terminal e execute:
```bash
git clone https://github.com/mateussf/droidcam-java.git
cd droidcam-java
```

### 2. Abrir no Android Studio
1. Abra o Android Studio.
2. Vá em **File > Open** e selecione a pasta do projeto clonado.
3. Aguarde o Gradle baixar as dependências (CameraX, NanoHTTPD, etc).

### 3. Configurar o Dispositivo
1. Conecte seu celular ao PC via USB.
2. No Android Studio, selecione seu dispositivo na barra superior.
3. Clique no ícone **Run (Play verde)**.

### 4. Deploy e Permissões
1. O app será instalado e aberto automaticamente.
2. **Importante:** Aceite a permissão de câmera que aparecerá na tela do celular para que a imagem seja gerada.
3. O IP do servidor aparecerá na interface do app (ex: `http://192.168.x.x:8080`).

### 5. Gerar o APK (Opcional)
Se quiser o arquivo para instalar em outros celulares sem o PC:
1. Vá em **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
2. Ao finalizar, clique em **Locate** na notificação para encontrar o arquivo gerado.

---

## 🎥 Configurando no OBS Studio

1. No OBS, adicione uma nova fonte de **Navegador**.
2. Na URL, coloque o IP exibido no celular (ex: `http://192.168.68.102:8080`).
3. **Correção de Rotação:** Se a imagem estiver de ponta-cabeça, clique com o botão direito na fonte > **Transformar** > **Girar 180 graus**.
4. Clique no botão **"Atualizar o cache da página atual"** nas propriedades da fonte para iniciar o fluxo de vídeo.

---

## 🧪 Conceitos Estudados

* **CameraX:** Captura e análise de frames em tempo real.
* **YUV_420_888:** Manipulação direta de buffers de imagem e conversão para NV21.
* **NanoHTTPD:** Implementação de um servidor web embarcado leve.
* **MJPEG Stream:** Protocolo de transmissão de vídeo baseado em sequências de imagens JPEG com delimitadores de pacotes.
* **Memory Management:** Uso de `ImageProxy.close()` e `flush()` para manter a fluidez e evitar travamentos.

---

## 🤝 Contribuições

Sinta-se à vontade para abrir Issues ou enviar Pull Requests.

**Desenvolvido por Mateus SF (@mateussf)** 🚀