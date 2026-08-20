package com.dao.ai;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {

    enum AiState { IDLE, LISTENING, THINKING, TALKING }

    private static final int REQ_RECORD_AUDIO = 1001;

    private ImageView avatar;
    private TextView stateText;
    private TextView aiBubble;
    private EditText input;
    private EditText endpointInput;
    private TextView connectionStatus;
    private AnimatorSet activeAnimation;
    private AiState state = AiState.IDLE;

    private SpeechRecognizer speechRecognizer;
    private Intent speechIntent;
    private TextToSpeech tts;

    private final AiClient aiClient = new AiClient();
    private List<ChatMessage> history;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatar = findViewById(R.id.avatar);
        stateText = findViewById(R.id.stateText);
        aiBubble = findViewById(R.id.aiBubble);
        input = findViewById(R.id.messageInput);

        Button send = findViewById(R.id.sendButton);
        Button listen = findViewById(R.id.listenButton);
        Button idle = findViewById(R.id.idleButton);
        Button saveEndpoint = findViewById(R.id.saveEndpointButton);
        Button testEndpoint = findViewById(R.id.testEndpointButton);
        endpointInput = findViewById(R.id.endpointInput);
        connectionStatus = findViewById(R.id.connectionStatus);

        String savedEndpoint = AiConfig.getChatEndpoint(this);
        endpointInput.setText(savedEndpoint);
        connectionStatus.setText(savedEndpoint.isEmpty()
                ? "Chưa cấu hình máy chủ."
                : "Đã lưu máy chủ AI.");

        history = ChatHistoryStore.load(this);

        tts = new TextToSpeech(this, this);
        setupSpeechRecognizer();

        avatar.post(() -> setState(AiState.IDLE));

        saveEndpoint.setOnClickListener(v -> {
            String endpoint = endpointInput.getText().toString().trim();
            AiConfig.setChatEndpoint(this, endpoint);
            connectionStatus.setText(endpoint.isEmpty()
                    ? "Đã xóa cấu hình máy chủ."
                    : "Đã lưu máy chủ AI.");
        });

        testEndpoint.setOnClickListener(v -> {
            String endpoint = endpointInput.getText().toString().trim();
            if (endpoint.isEmpty()) {
                connectionStatus.setText("Hãy nhập địa chỉ máy chủ trước.");
                return;
            }
            connectionStatus.setText("Đang kiểm tra...");
            aiClient.testHealth(endpoint, (ok, message) ->
                    runOnUiThread(() -> connectionStatus.setText(message)));
        });

        send.setOnClickListener(v -> sendMessage());

        listen.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.RECORD_AUDIO},
                        REQ_RECORD_AUDIO
                );
            } else {
                startListening();
            }
        });

        idle.setOnClickListener(v -> {
            if (speechRecognizer != null) speechRecognizer.stopListening();
            setState(AiState.IDLE);
            aiBubble.setText("DAO AI đã sẵn sàng.");
        });
    }

    private void sendMessage() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;

        input.setText("");
        history.add(new ChatMessage("user", text));
        ChatHistoryStore.save(this, history);

        setState(AiState.THINKING);
        aiBubble.setText("DAO AI: Đang suy nghĩ...");

        aiClient.send(this, history, new AiClient.ResultCallback() {
            @Override
            public void onSuccess(String reply) {
                runOnUiThread(() -> {
                    history.add(new ChatMessage("assistant", reply));
                    ChatHistoryStore.save(MainActivity.this, history);
                    aiBubble.setText("DAO AI: " + reply);
                    speak(reply);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    aiBubble.setText("DAO AI: " + message);
                    setState(AiState.IDLE);
                });
            }
        });
    }

    private void setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            aiBubble.setText("Thiết bị chưa hỗ trợ nhận dạng giọng nói.");
            return;
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                setState(AiState.LISTENING);
                aiBubble.setText("DAO AI: Đang lắng nghe...");
            }

            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {
                setState(AiState.THINKING);
                stateText.setText("Đang xử lý giọng nói...");
            }

            @Override
            public void onError(int error) {
                setState(AiState.IDLE);
                aiBubble.setText("DAO AI: Em chưa nghe rõ, thử lại nhé.");
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches =
                        results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);

                if (matches != null && !matches.isEmpty()) {
                    input.setText(matches.get(0));
                    input.setSelection(input.getText().length());
                    sendMessage();
                } else {
                    setState(AiState.IDLE);
                }
            }

            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        speechIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechIntent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        speechIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        speechIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
    }

    private void startListening() {
        if (speechRecognizer == null || speechIntent == null) {
            aiBubble.setText("DAO AI: Không thể mở nhận dạng giọng nói.");
            return;
        }
        speechRecognizer.cancel();
        speechRecognizer.startListening(speechIntent);
    }

    private void speak(String text) {
        setState(AiState.TALKING);
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dao_ai_reply");
        } else {
            avatar.postDelayed(() -> setState(AiState.IDLE), 1200);
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            int result = tts.setLanguage(new Locale("vi", "VN"));
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.getDefault());
            }

            tts.setSpeechRate(1.0f);
            tts.setPitch(1.05f);

            tts.setOnUtteranceProgressListener(
                    new android.speech.tts.UtteranceProgressListener() {
                        @Override
                        public void onStart(String utteranceId) {
                            runOnUiThread(() -> setState(AiState.TALKING));
                        }

                        @Override
                        public void onDone(String utteranceId) {
                            runOnUiThread(() -> setState(AiState.IDLE));
                        }

                        @Override
                        public void onError(String utteranceId) {
                            runOnUiThread(() -> setState(AiState.IDLE));
                        }
                    }
            );
        }
    }

    private void setState(AiState next) {
        state = next;
        stopAnimation();
        resetAvatar();

        switch (next) {
            case IDLE:
                stateText.setText("Đang ở trạng thái: Idle");
                runIdle();
                break;
            case LISTENING:
                stateText.setText("Đang ở trạng thái: Listening");
                runListening();
                break;
            case THINKING:
                stateText.setText("Đang ở trạng thái: Thinking");
                runThinking();
                break;
            case TALKING:
                stateText.setText("Đang ở trạng thái: Talking");
                runTalking();
                break;
        }
    }

    private void runIdle() {
        ObjectAnimator floatY = ObjectAnimator.ofFloat(avatar, View.TRANSLATION_Y, -7f, 7f);
        floatY.setDuration(1900);
        floatY.setRepeatMode(ObjectAnimator.REVERSE);
        floatY.setRepeatCount(ObjectAnimator.INFINITE);

        ObjectAnimator breatheX = ObjectAnimator.ofFloat(avatar, View.SCALE_X, 1f, 1.012f);
        breatheX.setDuration(1700);
        breatheX.setRepeatMode(ObjectAnimator.REVERSE);
        breatheX.setRepeatCount(ObjectAnimator.INFINITE);

        ObjectAnimator breatheY = ObjectAnimator.ofFloat(avatar, View.SCALE_Y, 1f, 1.012f);
        breatheY.setDuration(1700);
        breatheY.setRepeatMode(ObjectAnimator.REVERSE);
        breatheY.setRepeatCount(ObjectAnimator.INFINITE);

        activeAnimation = new AnimatorSet();
        activeAnimation.setInterpolator(new AccelerateDecelerateInterpolator());
        activeAnimation.playTogether(floatY, breatheX, breatheY);
        activeAnimation.start();

        avatar.postDelayed(blinkLoop, 2600);
    }

    private final Runnable blinkLoop = new Runnable() {
        @Override
        public void run() {
            if (state != AiState.IDLE) return;
            avatar.animate()
                    .scaleY(0.985f)
                    .setDuration(70)
                    .withEndAction(() ->
                            avatar.animate().scaleY(1.012f).setDuration(90).start())
                    .start();
            avatar.postDelayed(this, 3200);
        }
    };

    private void runListening() {
        ObjectAnimator pulseX = ObjectAnimator.ofFloat(avatar, View.SCALE_X, 1f, 1.035f);
        ObjectAnimator pulseY = ObjectAnimator.ofFloat(avatar, View.SCALE_Y, 1f, 1.035f);
        pulseX.setDuration(650);
        pulseY.setDuration(650);
        pulseX.setRepeatMode(ObjectAnimator.REVERSE);
        pulseY.setRepeatMode(ObjectAnimator.REVERSE);
        pulseX.setRepeatCount(ObjectAnimator.INFINITE);
        pulseY.setRepeatCount(ObjectAnimator.INFINITE);

        activeAnimation = new AnimatorSet();
        activeAnimation.playTogether(pulseX, pulseY);
        activeAnimation.start();
    }

    private void runThinking() {
        ObjectAnimator tilt = ObjectAnimator.ofFloat(avatar, View.ROTATION, -1.0f, 1.0f, -1.0f);
        tilt.setDuration(1000);
        tilt.setRepeatCount(ObjectAnimator.INFINITE);

        activeAnimation = new AnimatorSet();
        activeAnimation.playTogether(tilt);
        activeAnimation.start();
    }

    private void runTalking() {
        ObjectAnimator bob = ObjectAnimator.ofFloat(avatar, View.TRANSLATION_Y, 0f, -10f, 0f);
        ObjectAnimator tilt = ObjectAnimator.ofFloat(avatar, View.ROTATION, -1.2f, 1.2f, -1.2f);
        bob.setDuration(520);
        tilt.setDuration(520);
        bob.setRepeatCount(ObjectAnimator.INFINITE);
        tilt.setRepeatCount(ObjectAnimator.INFINITE);

        activeAnimation = new AnimatorSet();
        activeAnimation.playTogether(bob, tilt);
        activeAnimation.start();
    }

    private void stopAnimation() {
        avatar.removeCallbacks(blinkLoop);
        avatar.animate().cancel();
        if (activeAnimation != null) {
            activeAnimation.cancel();
            activeAnimation = null;
        }
    }

    private void resetAvatar() {
        avatar.setTranslationY(0f);
        avatar.setScaleX(1f);
        avatar.setScaleY(1f);
        avatar.setRotation(0f);
        avatar.setAlpha(1f);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_RECORD_AUDIO &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening();
        } else if (requestCode == REQ_RECORD_AUDIO) {
            aiBubble.setText("DAO AI cần quyền micro để nghe giọng nói.");
            setState(AiState.IDLE);
        }
    }

    @Override
    protected void onDestroy() {
        stopAnimation();

        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }

        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }

        super.onDestroy();
    }
}
