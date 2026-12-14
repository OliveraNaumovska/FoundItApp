package com.example.founditapp;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileFragment extends Fragment {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private enum ProfileListMode {NONE, MY_POSTS, RESOLVED_ITEMS, SAVED_ITEMS}

    private final ExecutorService avatarExecutor = Executors.newSingleThreadExecutor();

    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;
    private ImageView ivAvatar;
    private TextView tvUserName;
    private TextView tvListHeader;
    private RecyclerView rvProfileItems;
    private ItemAdapter profileItemsAdapter;
    private ProfileListMode activeMode = ProfileListMode.NONE;
    private String currentEmail = "";
    private String currentName = "";
    private File cameraTempFile = null;

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    avatarExecutor.execute(() -> {
                        Bitmap bmp = ImageUtils.loadBitmapWithExifRotation(requireContext(), uri);
                        String savedPath = ImageUtils.saveBitmapToFolder(
                                requireContext(), bmp, "avatars", "avatar"
                        );
                        runOnUiThreadSafe(() -> {
                            if (savedPath != null) {
                                applyAvatar(savedPath);
                            } else {
                                Toast.makeText(requireContext(), "Не може да се вчита сликата", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
            });

    private final ActivityResultLauncher<Uri> takeCameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && cameraTempFile != null && cameraTempFile.exists()) {
                    String path = cameraTempFile.getAbsolutePath();
                    avatarExecutor.execute(() -> {
                        Bitmap bmp = ImageUtils.loadBitmapFromFileWithExif(path);
                        String savedPath = ImageUtils.saveBitmapToFolder(
                                requireContext(), bmp, "avatars", "avatar_cam"
                        );
                        runOnUiThreadSafe(() -> {
                            if (savedPath != null) {
                                applyAvatar(savedPath);
                            }
                        });
                    });
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (Boolean.TRUE.equals(granted)) {
                    launchCamera();
                } else {
                    Toast.makeText(requireContext(), "Дозволата за камера е одбиена", Toast.LENGTH_SHORT).show();
                }
            });

    public ProfileFragment() {

    }

    private void runOnUiThreadSafe(Runnable action) {
        Activity activity = getActivity();
        if (activity != null && isAdded() && !activity.isFinishing() && !activity.isDestroyed()) {
            activity.runOnUiThread(action);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DatabaseHelper(requireContext());
        sessionManager = new SessionManager(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        ivAvatar = view.findViewById(R.id.ProfileAvatar);
        Button btnChangeAvatar = view.findViewById(R.id.ChangeAvatarBtn);
        Button btnRotateAvatar = view.findViewById(R.id.RotateAvatarBtn);
        tvUserName = view.findViewById(R.id.ProfileName);
        TextView tvUserEmail = view.findViewById(R.id.ProfileEmail);
        Button btnEditName = view.findViewById(R.id.btnEditName);
        Button btnChangePassword = view.findViewById(R.id.btnChangePassword);
        Button btnLogout = view.findViewById(R.id.Logout);
        Button btnMyPosts = view.findViewById(R.id.MyPosts);
        Button btnResolvedItems = view.findViewById(R.id.SavedItems);
        Button btnMySavedItems = view.findViewById(R.id.MySavedItems);
        tvListHeader = view.findViewById(R.id.ProfileListHeader);
        rvProfileItems = view.findViewById(R.id.ProfileItemsRecycler);

        rvProfileItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        profileItemsAdapter = new ItemAdapter(requireContext(), new ArrayList<>(), () -> {
            if (activeMode == ProfileListMode.SAVED_ITEMS) {
                showList(ProfileListMode.SAVED_ITEMS);
            }
        });
        rvProfileItems.setAdapter(profileItemsAdapter);

        currentName = sessionManager.getUserName();
        currentEmail = sessionManager.getUserEmail();

        if (currentName.isEmpty()) {
            String extraName = requireActivity().getIntent().getStringExtra("user_name");
            currentName = (extraName != null && !extraName.trim().isEmpty()) ? extraName.trim() : "Корисник";
        }
        if (currentEmail.isEmpty()) {
            String extraEmail = requireActivity().getIntent().getStringExtra("user_email");
            currentEmail = (extraEmail != null && !extraEmail.trim().isEmpty()) ? extraEmail.trim() : "";
        }

        updateNameDisplay();
        tvUserEmail.setText(getString(R.string.email) + ": " + (currentEmail.isEmpty() ? "Не е најавен" : currentEmail));

        loadSavedAvatar();

        ivAvatar.setOnClickListener(v -> showAvatarSourceDialog());
        btnChangeAvatar.setOnClickListener(v -> showAvatarSourceDialog());
        btnRotateAvatar.setOnClickListener(v -> rotateCurrentAvatar());

        btnEditName.setOnClickListener(v -> showEditNameDialog());
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        btnMyPosts.setOnClickListener(v -> showList(ProfileListMode.MY_POSTS));
        btnResolvedItems.setOnClickListener(v -> showList(ProfileListMode.RESOLVED_ITEMS));
        btnMySavedItems.setOnClickListener(v -> showList(ProfileListMode.SAVED_ITEMS));

        btnLogout.setOnClickListener(v -> {
            sessionManager.logout();
            Intent intent = new Intent(requireContext(), OpenActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            requireActivity().finish();
        });
        Button btnDeleteAccount = view.findViewById(R.id.btnDeleteAccount);
        btnDeleteAccount.setOnClickListener(v -> confirmAndDeleteAccount());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (activeMode != ProfileListMode.NONE) {
            showList(activeMode);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        avatarExecutor.shutdown();
    }

    private void updateNameDisplay() {
        if (tvUserName != null) {
            tvUserName.setText(getString(R.string.username) + " " + currentName);
        }
    }

    private void styleDialogEditText(EditText editText, String hint, int inputType) {
        int textColor = ContextCompat.getColor(requireContext(), R.color.darkRedText);
        int hintColor = ContextCompat.getColor(requireContext(), R.color.hintRed);
        editText.setInputType(inputType);
        editText.setHint(hint);
        editText.setTextColor(textColor);
        editText.setHintTextColor(hintColor);
    }

    private void applyThemeToDialog(AlertDialog dialog) {
        Button posBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        Button negBtn = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        int redText = ContextCompat.getColor(requireContext(), R.color.redText);
        int darkRedText = ContextCompat.getColor(requireContext(), R.color.darkRedText);
        if (posBtn != null) {
            posBtn.setTextColor(redText);
        }
        if (negBtn != null) {
            negBtn.setTextColor(darkRedText);
        }
    }

    private void showEditNameDialog() {
        if (currentEmail == null || currentEmail.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Нема активен најавен корисник.", Toast.LENGTH_SHORT).show();
            return;
        }

        EditText input = new EditText(requireContext());
        styleDialogEditText(
                input,
                getString(R.string.fullname),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );
        input.setText(currentName);
        input.setSelection(input.getText().length());

        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Промени име и презиме")
                .setView(container)
                .setPositiveButton(getString(R.string.save), (d, which) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty()) {
                        Toast.makeText(requireContext(), "Внеси име и презиме.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean updated = dbHelper.updateUserFullName(currentEmail, newName);
                    if (updated) {
                        currentName = newName;
                        sessionManager.saveUserSession(currentEmail, currentName);
                        updateNameDisplay();
                        Toast.makeText(requireContext(), "Името и презимето се ажурирани.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Настана грешка при ажурирање.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .create();

        dialog.setOnShowListener(d -> applyThemeToDialog(dialog));
        dialog.show();
    }

    private void showChangePasswordDialog() {
        if (currentEmail == null || currentEmail.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Нема активен најавен корисник.", Toast.LENGTH_SHORT).show();
            return;
        }

        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        int passType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;

        EditText etCurrentPass = new EditText(requireContext());
        styleDialogEditText(etCurrentPass, "Тековна лозинка", passType);

        EditText etNewPass = new EditText(requireContext());
        styleDialogEditText(etNewPass, "Нова лозинка (мин. 8 карактери)", passType);

        EditText etConfirmPass = new EditText(requireContext());
        styleDialogEditText(etConfirmPass, "Потврди нова лозинка", passType);

        container.addView(etCurrentPass);
        container.addView(etNewPass);
        container.addView(etConfirmPass);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Промени лозинка")
                .setView(container)
                .setPositiveButton(getString(R.string.save), (d, which) -> {
                    String currentPass = etCurrentPass.getText().toString().trim();
                    String newPass = etNewPass.getText().toString().trim();
                    String confirmPass = etConfirmPass.getText().toString().trim();

                    if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                        Toast.makeText(requireContext(), "Пополни ги сите полиња.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!dbHelper.verifyUserPassword(currentEmail, currentPass)) {
                        Toast.makeText(requireContext(), "Тековната лозинка не е точна.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (newPass.length() < MIN_PASSWORD_LENGTH) {
                        Toast.makeText(requireContext(), "Новата лозинка мора да има најмалку 8 карактери.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!newPass.equals(confirmPass)) {
                        Toast.makeText(requireContext(), "Новите лозинки не се совпаѓаат.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    boolean updated = dbHelper.updateUserPassword(currentEmail, newPass);
                    if (updated) {
                        Toast.makeText(requireContext(), "Лозинката е успешно променета.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Настана грешка при промена на лозинката.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .create();

        dialog.setOnShowListener(d -> applyThemeToDialog(dialog));
        dialog.show();
    }

    private void confirmAndDeleteAccount() {
        if (currentEmail == null || currentEmail.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Нема активен најавен корисник.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Бришење на профил")
                .setMessage("Дали си сигурен дека сакаш трајно да го избришеш профилот и сите твои објави?")
                .setPositiveButton("Избриши", (dialog, which) -> {
                    boolean deleted = dbHelper.deleteAccountAndPosts(currentEmail);
                    if (deleted) {
                        sessionManager.logout();
                        Toast.makeText(requireContext(), "Профилот и сите негови објави се избришани.", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(requireContext(), OpenActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        requireActivity().finish();
                    } else {
                        Toast.makeText(requireContext(), "Настана грешка при бришење на профилот.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private int resolveDefaultAvatarRes(String email) {
        if (email == null) return R.drawable.profile_pic;
        switch (email.trim().toLowerCase()) {
            case "lilitheprincess@gmail.com":
                return R.drawable.liliprofile;
            case "bribrithequeen@gmail.com":
                return R.drawable.bribriprofile;
            case "marko123@yahoo.com":
                return R.drawable.markoprofile;
            case "maja123@yahoo.com":
                return R.drawable.majaprofile;
            default:
                return R.drawable.profile_pic;
        }
    }

    private void loadSavedAvatar() {
        int fallbackRes = resolveDefaultAvatarRes(currentEmail);
        String path = sessionManager.getAvatarPath(currentEmail);
        if (path == null || path.trim().isEmpty()) {
            ivAvatar.setImageResource(fallbackRes);
            return;
        }
        avatarExecutor.execute(() -> {
            Bitmap bmp = ImageUtils.loadBitmapFromFileWithExif(path);
            runOnUiThreadSafe(() -> {
                if (bmp != null) {
                    ivAvatar.setImageBitmap(bmp);
                } else {
                    ivAvatar.setImageResource(fallbackRes);
                }
            });
        });
    }

    private void rotateCurrentAvatar() {
        String currentPath = sessionManager.getAvatarPath(currentEmail);
        int fallbackRes = resolveDefaultAvatarRes(currentEmail);
        String pkgName = requireContext().getPackageName();
        avatarExecutor.execute(() -> {
            Bitmap currentBmp = ImageUtils.loadBitmapFromFileWithExif(currentPath);
            if (currentBmp == null) {
                currentBmp = ImageUtils.loadBitmapWithExifRotation(
                        requireContext(),
                        Uri.parse("android.resource://" + pkgName + "/" + fallbackRes)
                );
            }
            Bitmap rotated = ImageUtils.rotateBitmap(currentBmp, 90f);
            String newPath = ImageUtils.saveBitmapToFolder(requireContext(), rotated, "avatars", "avatar_rot");
            runOnUiThreadSafe(() -> {
                if (newPath != null) {
                    applyAvatar(newPath);
                }
            });
        });
    }

    private void showAvatarSourceDialog() {
        String[] options = {"Избери од галерија", "Сликај со камера"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Профилна слика")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        pickGalleryLauncher.launch("image/*");
                    } else {
                        checkCameraPermissionAndLaunch();
                    }
                })
                .show();
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File cacheDir = new File(requireContext().getCacheDir(), "camera_temp");
            if (!cacheDir.exists() && !cacheDir.mkdirs()) return;
            cameraTempFile = new File(cacheDir, "avatar_" + System.currentTimeMillis() + ".jpg");
            Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".fileprovider", cameraTempFile);
            takeCameraLauncher.launch(uri);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Не може да се отвори камерата", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyAvatar(String path) {
        sessionManager.saveAvatarPath(currentEmail, path);
        loadSavedAvatar();
    }

    private void showList(ProfileListMode mode) {
        activeMode = mode;
        List<Item> items;
        String headerText;

        if (currentEmail.isEmpty()) {
            Toast.makeText(requireContext(), "Најави се со сметка за оваа листа.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (mode == ProfileListMode.MY_POSTS) {
            items = dbHelper.getItemsByOwner(currentEmail);
            headerText = "Мои објави (" + items.size() + ")";
        } else if (mode == ProfileListMode.RESOLVED_ITEMS) {
            items = dbHelper.getResolvedItemsByOwner(currentEmail);
            headerText = "Решени предмети (" + items.size() + ")";
        } else {
            items = dbHelper.getSavedItemsByUser(currentEmail);
            headerText = "Зачувани предмети (" + items.size() + ")";
        }

        tvListHeader.setVisibility(View.VISIBLE);
        tvListHeader.setText(headerText);
        rvProfileItems.setVisibility(View.VISIBLE);
        profileItemsAdapter.updateItems(items);

        if (items.isEmpty()) {
            Toast.makeText(requireContext(), "Нема предмети за приказ во оваа листа.", Toast.LENGTH_SHORT).show();
        }
    }
}