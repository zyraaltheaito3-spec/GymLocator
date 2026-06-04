package com.bobis.gymlocator.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.bobis.gymlocator.data.repository.AuthRepository;

public class AuthViewModel extends ViewModel {

    public enum State { IDLE, LOADING, SUCCESS, ERROR }

    public static class Result {
        public final State state;
        public final String message;
        public Result(State s, String m) { this.state = s; this.message = m; }
    }

    private final AuthRepository auth = AuthRepository.get();
    private final MutableLiveData<Result> result = new MutableLiveData<>(new Result(State.IDLE, null));
    private String pendingRole = "USER";

    public LiveData<Result> getResult() { return result; }

    public void setPendingRole(String role) { this.pendingRole = role; }
    public String getPendingRole() { return pendingRole; }

    public boolean isSignedIn() { return auth.isSignedIn(); }

    public void signIn(@NonNull String email, @NonNull String password) {
        result.postValue(new Result(State.LOADING, null));
        auth.signIn(email.trim(), password)
                .addOnSuccessListener(r -> result.postValue(new Result(State.SUCCESS, null)))
                .addOnFailureListener(e -> result.postValue(new Result(State.ERROR, friendly(e))));
    }

    public void register(@NonNull String name, @NonNull String email,
                         @NonNull String password, @NonNull String role) {
        result.postValue(new Result(State.LOADING, null));
        auth.register(email.trim(), password, name.trim(), role)
                .addOnSuccessListener(r -> result.postValue(new Result(State.SUCCESS, null)))
                .addOnFailureListener(e -> result.postValue(new Result(State.ERROR, friendly(e))));
    }

    public void signInWithGoogle(@NonNull String idToken) {
        result.postValue(new Result(State.LOADING, null));
        auth.signInWithGoogle(idToken, pendingRole)
                .addOnSuccessListener(v -> result.postValue(new Result(State.SUCCESS, null)))
                .addOnFailureListener(e -> result.postValue(new Result(State.ERROR, friendly(e))));
    }

    public void signOut() { auth.signOut(); }

    public void resetResult() { result.postValue(new Result(State.IDLE, null)); }

    private String friendly(Throwable t) {
        String m = t.getLocalizedMessage();
        if (m == null || m.isEmpty()) return "Something went wrong. Try again.";
        return m;
    }
}
