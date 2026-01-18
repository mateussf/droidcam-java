package com.example.droidcamjava;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;

// IMPORT CORRETO PARA NANOHTTPD 2.3.1
import fi.iki.elonen.NanoHTTPD;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.ByteBuffer; // O correto é java.nio
import java.util.Enumeration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private PreviewView previewView;
    private TextView txtIp;
    private MjpegServer server;

    private long lastFrameTime = 0;

    private PipedOutputStream pipedOutputStream = new PipedOutputStream();
    private PipedInputStream pipedInputStream;


    // Adicione isso no topo da classe MainActivity
    private final ExecutorService storageExecutor = Executors.newSingleThreadExecutor();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Vincule os componentes da tela primeiro!
        previewView = findViewById(R.id.previewView);
        txtIp = findViewById(R.id.txtIp);

        // 2. Inicialize os canais de dados
        try {
            // 1. Cria a saída
            pipedOutputStream = new PipedOutputStream();
            // 2. Conecta a entrada DIRETAMENTE na saída (5MB de buffer)
            // Troque o valor no PipedInputStream
            pipedInputStream = new PipedInputStream(pipedOutputStream, 1024 * 256);
        } catch (IOException e) {
            Log.e("ERRO", "Falha ao conectar os canais de dados");
        }

        // 3. Inicie o servidor
        startHttpServer();

        // 4. Agora sim, chame a função que criamos acima
        checkPermissionsAndStartCamera();
    }

    private void checkPermissionsAndStartCamera() {
        // Verifica se já temos permissão de câmera
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera(); // Se sim, liga a câmera
        } else {
            // Se não, pede permissão ao usuário
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 100);
        }
    }

    // ESTE MÉTODO É CHAMADO QUANDO VOCÊ CLICA EM "PERMITIR" NO CELULAR
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera(); // Agora sim a câmera liga após o seu clique
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // Analisador de frames: aqui convertemos para JPEG em tempo real
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        // Tente remover o setTargetResolution se ele existir,
                        // deixe o Android escolher a melhor e nosso novo imageToJpeg se vira.
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                // ... dentro do startCamera ...
                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), image -> {
                    byte[] jpeg = imageToJpeg(image);
                    if (jpeg != null) {
                        pushFrameToStream(jpeg);
                    }
                    image.close(); // <--- ISSO É O QUE FAZ O VÍDEO CONTINUAR CORRENDO!
                });

                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis);
            } catch (ExecutionException | InterruptedException e) { e.printStackTrace(); }
        }, ContextCompat.getMainExecutor(this));
    }

    private byte[] imageToJpeg(ImageProxy image) {
        try {
            ImageProxy.PlaneProxy[] planes = image.getPlanes();
            ByteBuffer yBuffer = planes[0].getBuffer();
            ByteBuffer uBuffer = planes[1].getBuffer();
            ByteBuffer vBuffer = planes[2].getBuffer();

            // Pegamos os tamanhos exatos de cada canal
            int ySize = yBuffer.remaining();
            int uSize = uBuffer.remaining();
            int vSize = vBuffer.remaining();

            // Criamos o array NV21 com o tamanho total correto
            byte[] nv21 = new byte[ySize + uSize + vSize];

            // 1. Copiamos o brilho (Y)
            yBuffer.get(nv21, 0, ySize);

            // 2. No formato NV21, o V vem antes do U.
            // Se inverter aqui, a imagem fica verde ou azul!
            vBuffer.get(nv21, ySize, vSize);
            uBuffer.get(nv21, ySize + vSize, uSize);

            // Criamos a imagem com as dimensões reais do frame
            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, image.getWidth(), image.getHeight(), null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();

            // Comprimimos para JPEG (qualidade 50 para ser rápido)
            yuvImage.compressToJpeg(new Rect(0, 0, image.getWidth(), image.getHeight()), 50, out);

            byte[] result = out.toByteArray();
            out.close();




            return result;
        } catch (Exception e) {
            return null;
        }
    }

    private void pushFrameToStream(byte[] jpeg) {
        if (jpeg == null || pipedOutputStream == null) return;

        // Em vez de criar mil threads, usamos uma fila única (SingleThreadExecutor)
        storageExecutor.execute(() -> {
            try {
                String header = "--frame\r\n" +
                        "Content-Type: image/jpeg\r\n" +
                        "Content-Length: " + jpeg.length + "\r\n\r\n";

                pipedOutputStream.write(header.getBytes());
                pipedOutputStream.write(jpeg);
                pipedOutputStream.write("\r\n".getBytes());
                pipedOutputStream.flush();
            } catch (IOException e) {
                // Se o navegador fechar, o erro morre aqui sem crashar o app
            }
        });
    }

    private void startHttpServer() {
        // Usamos a porta 8080 e garantimos que o servidor aceite qualquer conexão
        server = new MjpegServer(8080);
        try {
            server.start();
            txtIp.setText("http://" + getLocalIpAddress() + ":8080");
        } catch (IOException e) {
            Log.e("SERVER", "Erro ao iniciar: " + e.getMessage());
        }
    }

    private class MjpegServer extends NanoHTTPD {
        public MjpegServer(int port) {
            super(port);
        }

        @Override
        public Response serve(IHTTPSession session) {
            // Certifique-se de que o boundary aqui é igual ao que você envia no pushFrameToStream
            Response res = newChunkedResponse(Response.Status.OK, "multipart/x-mixed-replace; boundary=--frame", pipedInputStream);

            // O OBS exige estes headers para manter o stream aberto
            res.addHeader("Connection", "keep-alive");
            res.addHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            res.addHeader("Pragma", "no-cache");
            res.addHeader("Expires", "0");

            return res;
        }
    }

    private String getLocalIpAddress() {
        try {
            for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces(); en.hasMoreElements();) {
                NetworkInterface intf = en.nextElement();
                for (Enumeration<InetAddress> enumIpAddr = intf.getInetAddresses(); enumIpAddr.hasMoreElements();) {
                    InetAddress inetAddress = enumIpAddr.nextElement();
                    if (!inetAddress.isLoopbackAddress() && inetAddress instanceof Inet4Address) {
                        return inetAddress.getHostAddress();
                    }
                }
            }
        } catch (Exception ex) { ex.printStackTrace(); }
        return "0.0.0.0";
    }
}