// Production environment — swapped in automatically for `ng build`
// (see "fileReplacements" in angular.json). Dev builds keep using
// src/environments/environment.ts (http://localhost:8080).
//
// IMPORTANT: apiBaseUrl below must be your deployed Spring Boot URL
// (Render). If your Render service got a different URL, update this
// value and redeploy the frontend on Vercel.
export const environment = {
  production: true,

  apiBaseUrl: 'https://godavaris-kitchen-backend.onrender.com',

  googleClientId:
    '424635205608-cd2bb5sp7ig0dj40fvbevsod32rnlvqd.apps.googleusercontent.com'
};
