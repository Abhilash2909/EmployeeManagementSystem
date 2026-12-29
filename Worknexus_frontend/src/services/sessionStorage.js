const TOKEN_KEY = "worknexus_token";
const USER_KEY = "worknexus_user";
const LEGACY_TOKEN_KEY = "ems_token";
const LEGACY_USER_KEY = "ems_user";

const readSessionValue = (key, legacyKey) => {
  const current = localStorage.getItem(key);
  if (current !== null) {
    return current;
  }

  const legacy = localStorage.getItem(legacyKey);
  if (legacy !== null) {
    localStorage.setItem(key, legacy);
    localStorage.removeItem(legacyKey);
  }
  return legacy;
};

export const readSessionToken = () => readSessionValue(TOKEN_KEY, LEGACY_TOKEN_KEY);
export const readSessionUser = () => readSessionValue(USER_KEY, LEGACY_USER_KEY);

export const saveSession = (token, user) => {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
  localStorage.removeItem(LEGACY_TOKEN_KEY);
  localStorage.removeItem(LEGACY_USER_KEY);
};

export const clearSession = () => {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  localStorage.removeItem(LEGACY_TOKEN_KEY);
  localStorage.removeItem(LEGACY_USER_KEY);
};
