package com.fahim.geminiapistarter;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.type.GenerateContentResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;

public class MainActivity extends AppCompatActivity {

    private EditText promptEditText;
    private ProgressBar progressBar;
    private ListView conversationListView;
    private ArrayAdapter<String> conversationAdapter;
    private ArrayList<String> conversationList;
    private ImageButton micButton;
    private Switch darkModeSwitch;

    private PreferencesManager preferencesManager;
    private UserPreferences userPreferences;
    private AppDatabase database;
    private ConversationDao conversationDao;
    private ExecutorService executorService;

    // Voice input launcher
    private ActivityResultLauncher<Intent> speechRecognitionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Load preferences before super.onCreate() to avoid flicker
        preferencesManager = new PreferencesManager(this);
        userPreferences = preferencesManager.getUserPreferences();

        if (userPreferences.isUseDarkTheme()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Init database
        database = AppDatabase.getDatabase(this);
        conversationDao = database.conversationDao();
        executorService = Executors.newSingleThreadExecutor();

        // UI setup
        promptEditText = findViewById(R.id.promptEditText);
        ImageButton submitPromptButton = findViewById(R.id.sendButton);
        micButton = findViewById(R.id.micButton);
        progressBar = findViewById(R.id.progressBar);
        conversationListView = findViewById(R.id.conversationListView);
        darkModeSwitch = findViewById(R.id.switch_dark_mode);

        // Conversation list
        conversationList = new ArrayList<>();
        conversationAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, conversationList);
        conversationListView.setAdapter(conversationAdapter);

        // ✅ Make sure new messages appear at bottom, old on scroll up
        conversationListView.setStackFromBottom(true);
        conversationListView.setTranscriptMode(ListView.TRANSCRIPT_MODE_ALWAYS_SCROLL);

        // Speech recognition
        setupSpeechRecognition();

        // Apply prefs (text size, welcome message, etc.)
        applyUserPreferences();

        // Dark Mode switch
        setupDarkModeSwitch();

        // Load old conversations
        loadConversationHistory();

        // Gemini model
        GenerativeModel generativeModel = new GenerativeModel("gemini-2.0-flash",
                BuildConfig.API_KEY);

        // Send button click
        submitPromptButton.setOnClickListener(v -> {
            String prompt = promptEditText.getText().toString();
            promptEditText.setError(null);
            if (prompt.isEmpty()) {
                promptEditText.setError(getString(R.string.field_cannot_be_empty));
                return;
            }

            // Add user message
            conversationList.add(userPreferences.getUserName() + ": " + prompt);
            conversationAdapter.notifyDataSetChanged();
            scrollListViewToBottom();
            promptEditText.setText("");

            progressBar.setVisibility(VISIBLE);

            generativeModel.generateContent(prompt, new Continuation<>() {
                @NonNull
                @Override
                public CoroutineContext getContext() {
                    return EmptyCoroutineContext.INSTANCE;
                }

                @Override
                public void resumeWith(@NonNull Object o) {
                    GenerateContentResponse response = (GenerateContentResponse) o;
                    String responseString = response.getText();
                    if (responseString == null) responseString = "(no response)";
                    Log.d("Response", responseString);

                    String aiResponse = "AI: " + responseString;

                    String finalResponseString = responseString;
                    runOnUiThread(() -> {
                        progressBar.setVisibility(GONE);
                        conversationList.add(aiResponse);
                        conversationAdapter.notifyDataSetChanged();
                        scrollListViewToBottom();

                        saveConversation(prompt, finalResponseString, "general");
                    });
                }
            });
        });

        // Mic button click
        micButton.setOnClickListener(v -> {
            if (userPreferences.isEnableVoiceInput()) {
                startSpeechRecognition();
            } else {
                Toast.makeText(this, "Voice input is disabled", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupSpeechRecognition() {
        speechRecognitionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            ArrayList<String> results = result.getData()
                                    .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                            if (results != null && !results.isEmpty()) {
                                promptEditText.setText(results.get(0));
                            }
                        } else {
                            Toast.makeText(MainActivity.this,
                                    "Speech recognition failed", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    private void startSpeechRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, userPreferences.getPreferredLanguage());

        try {
            speechRecognitionLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Speech not supported", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadConversationHistory() {
        executorService.execute(() -> {
            List<Conversation> conversations = conversationDao.getAllConversations();

            // ✅ Reverse order so newest is last
            Collections.reverse(conversations);

            runOnUiThread(() -> {
                for (Conversation conversation : conversations) {
                    conversationList.add(userPreferences.getUserName() + ": " + conversation.getUserMessage());
                    conversationList.add("AI: " + conversation.getAiResponse());
                }
                conversationAdapter.notifyDataSetChanged();
                scrollListViewToBottom();
            });
        });
    }

    private void saveConversation(String userMessage, String aiResponse, String category) {
        executorService.execute(() -> {
            Conversation conversation = new Conversation(userMessage, aiResponse, category);
            conversationDao.insert(conversation);
        });
    }

    private void applyUserPreferences() {
        // Text size
        float size;
        switch (userPreferences.getTextSize()) {
            case 0: size = 14f; break;
            case 2: size = 20f; break;
            default: size = 16f;
        }
        promptEditText.setTextSize(size);

        // Welcome only first run
        if (preferencesManager.isFirstRun()) {
            Toast.makeText(this,
                    "Welcome " + userPreferences.getUserName() + "!", Toast.LENGTH_LONG).show();
            preferencesManager.setFirstRunCompleted();
        }
    }

    private void setupDarkModeSwitch() {
        if (darkModeSwitch == null) return;

        darkModeSwitch.setChecked(userPreferences.isUseDarkTheme());

        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            userPreferences.setUseDarkTheme(isChecked);
            preferencesManager.saveUserPreferences(userPreferences);

            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO
            );
        });
    }

    private void scrollListViewToBottom() {
        conversationListView.post(() -> {
            if (conversationAdapter.getCount() > 0) {
                conversationListView.setSelection(conversationAdapter.getCount() - 1);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
