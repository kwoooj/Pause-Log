import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import api from '../api/index';

// Access Token은 메모리에만 보관 (XSS 방어)
// Refresh Token은 HttpOnly 쿠키로만 관리 (JS 접근 불가)
const USER_KEY = 'booklog_user';

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref('');
  const user = ref(JSON.parse(sessionStorage.getItem(USER_KEY) || 'null'));

  const isLoggedIn = computed(() => Boolean(accessToken.value && user.value));

  const login = async ({ userId, password }) => {
    const { data } = await api.post('/auth/login', { userId, password });
    accessToken.value = data.accessToken;
    user.value = {
      userId: data.userId,
      nickname: data.nickname,
      profileImage: data.profileImage,
      bio: data.bio,
    };
    sessionStorage.setItem(USER_KEY, JSON.stringify(user.value));
    return data;
  };

  const signup = async (payload) => {
    await api.post('/auth/register', payload);
    return login({ userId: payload.userId, password: payload.password });
  };

  const setAccessToken = (token) => {
    accessToken.value = token;
  };

  const setUser = (nextUser) => {
    user.value = nextUser;
    sessionStorage.setItem(USER_KEY, JSON.stringify(nextUser));
  };

  const logout = async () => {
    try { await api.post('/auth/logout'); } catch {}
    accessToken.value = '';
    user.value = null;
    sessionStorage.removeItem(USER_KEY);
  };

  return { accessToken, user, isLoggedIn, login, signup, setAccessToken, setUser, logout };
});
