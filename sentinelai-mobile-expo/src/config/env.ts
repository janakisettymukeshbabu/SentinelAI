import { getApiUrl } from './getApiUrl';

export const ENV = {
  API_BASE_URL: getApiUrl(),
  WEB_GOOGLE_CLIENT_ID: process.env.EXPO_PUBLIC_WEB_GOOGLE_CLIENT_ID || '511188973549-n1njejb8foka91apftugf0ic4p3l3gt7.apps.googleusercontent.com',
  ANDROID_GOOGLE_CLIENT_ID: process.env.EXPO_PUBLIC_ANDROID_GOOGLE_CLIENT_ID || '511188973549-q6qshu7vigs7rjqrj3ju4qkobj5orlpj.apps.googleusercontent.com',
  IOS_GOOGLE_CLIENT_ID: process.env.EXPO_PUBLIC_IOS_GOOGLE_CLIENT_ID || '',
};
