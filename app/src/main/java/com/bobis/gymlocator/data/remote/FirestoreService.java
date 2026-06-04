package com.bobis.gymlocator.data.remote;

import com.bobis.gymlocator.util.Constants;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class FirestoreService {

    private static volatile FirestoreService instance;
    private final FirebaseFirestore db;

    private FirestoreService() {
        this.db = FirebaseFirestore.getInstance();
    }

    public static FirestoreService get() {
        if (instance == null) {
            synchronized (FirestoreService.class) {
                if (instance == null) instance = new FirestoreService();
            }
        }
        return instance;
    }

    public FirebaseFirestore db() {
        return db;
    }

    public CollectionReference users() {
        return db.collection(Constants.COLLECTION_USERS);
    }

    public DocumentReference user(String uid) {
        return users().document(uid);
    }

    public CollectionReference gyms() {
        return db.collection(Constants.COLLECTION_GYMS);
    }

    public DocumentReference gym(String gymId) {
        return gyms().document(gymId);
    }

    public CollectionReference reviews() {
        return db.collection(Constants.COLLECTION_REVIEWS);
    }
}
