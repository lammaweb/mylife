// Import the functions you need from the SDKs you need
import { initializeApp } from "firebase/app";
import { getAnalytics } from "firebase/analytics";
// TODO: Add SDKs for Firebase products that you want to use
// https://firebase.google.com/docs/web/setup#available-libraries

// Your web app's Firebase configuration
// For Firebase JS SDK v7.20.0 and later, measurementId is optional
const firebaseConfig = {
  apiKey: "AIzaSyDAkGkPPi9qrzkIBpg2eNnmotuBgqyoa2o",
  authDomain: "my-life-fa2e7.firebaseapp.com",
  projectId: "my-life-fa2e7",
  storageBucket: "my-life-fa2e7.firebasestorage.app",
  messagingSenderId: "900663370145",
  appId: "1:900663370145:web:10e39d373c198d0a21abe0",
  measurementId: "G-S8QV9D30XF"
};

// Initialize Firebase
const app = initializeApp(firebaseConfig);
const analytics = getAnalytics(app);