import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";

const firebaseConfig = {
  apiKey: "AIzaSyCdpYaalUrXVBj4wR2CIaSAGw3kguGtJkc",
  authDomain: "sentine-ai-75ad5.firebaseapp.com",
  projectId: "sentine-ai-75ad5",
  storageBucket: "sentine-ai-75ad5.firebasestorage.app",
  messagingSenderId: "511188973549",
  appId: "1:511188973549:web:56e0642028bd8ec23259e4",
  measurementId: "G-P5F3PYVCVT"
};

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const googleProvider = new GoogleAuthProvider();

export { app, auth, googleProvider };
