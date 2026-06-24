import { computed, ref } from 'vue';
import { defineStore } from 'pinia';

// [인증 복구 작업 적용 위치: API import]
// 실제 적용 시 위 import를 아래처럼 변경해 공통 Refresh 함수를 함께 가져온다.
import api, { refreshAccessToken } from '../api/index';
// [정적 로직 검사 결과] default export api와 named export refreshAccessToken의 역할이 충돌하지 않는다.

// Access Token은 메모리에만 보관 (XSS 방어)
// Refresh Token은 HttpOnly 쿠키로만 관리 (JS 접근 불가)
const USER_KEY = 'booklog_user';

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref('');
  const user = ref(JSON.parse(sessionStorage.getItem(USER_KEY) || 'null'));

  // [인증 복구 작업 적용 위치: 인증 상태 선언]
  // 실제 적용 시 최초 복구 완료 여부와 중복 복구 요청 방지 Promise를 추가한다.
  const authInitialized = ref(false);
  let restorePromise = null;

  const isLoggedIn = computed(() => Boolean(accessToken.value && user.value));

  // [인증 복구 작업 적용 위치: isLoggedIn 선언 바로 아래]
  // 서버 요청 없이 메모리와 sessionStorage의 인증 정보만 정리한다.
  const clearSession = () => {
    accessToken.value = '';
    user.value = null;
    sessionStorage.removeItem(USER_KEY);
  };
  //
  // 앱 최초 진입 시 Refresh Token으로 Access Token과 사용자 정보를 순서대로 복구한다.
  const restoreSession = async () => {
    if (authInitialized.value) {
      return isLoggedIn.value;
    }
  
    if (restorePromise) {
      return restorePromise;
    }
  
    restorePromise = (async () => {
      try {
        const { data } = await refreshAccessToken();
        accessToken.value = data.accessToken;
  
        const { data: currentUser } = await api.get('/users/me');
        setUser(currentUser);
  
        return true;
      } catch {
        clearSession();
        return false;
      } finally {
        authInitialized.value = true;
        restorePromise = null;
      }
    })();
  
    return restorePromise;
  };
  //  [정적 로직 검사 결과]
  // - 동일 시점의 복구 호출은 하나의 restorePromise를 공유하므로 Refresh Token Rotation 충돌을 방지한다.
  // - Access Token을 먼저 저장한 후 /users/me를 호출하므로 요청 인터셉터가 Authorization 헤더를 추가할 수 있다.
  // - 복구 성공 시 user와 accessToken이 모두 존재해 기존 isLoggedIn 계산식이 true가 된다.
  // - 복구 실패 시 로컬 상태를 정리하고 false를 반환하므로 라우터 가드가 로그인 화면으로 이동할 수 있다.

  /** 소셜 로그인: OAuthCallbackView 에서 서버 콜백 응답을 받아 세션 설정 */
  const socialLogin = (loginResponse) => {
    accessToken.value = loginResponse.accessToken;
    authInitialized.value = true;
    user.value = {
      userId:       loginResponse.userId,
      nickname:     loginResponse.nickname,
      profileImage: loginResponse.profileImage,
      bio:          loginResponse.bio,
      provider:     loginResponse.provider ?? 'LOCAL',
    };
    sessionStorage.setItem(USER_KEY, JSON.stringify(user.value));
  };

  const login = async ({ userId, password }) => {
    const { data } = await api.post('/auth/login', { userId, password });
    accessToken.value = data.accessToken;
    // [인증 복구 작업 적용 위치: 로그인 성공 직후]
    // 실제 적용 시 정상 로그인을 초기화 완료 상태로 표시한다.
    authInitialized.value = true;
    user.value = {
      userId:       data.userId,
      nickname:     data.nickname,
      profileImage: data.profileImage,
      bio:          data.bio,
      provider:     data.provider ?? 'LOCAL',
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
    // [인증 복구 작업 적용 위치: 기존 logout 함수 전체]
    // 실제 적용 시 서버 로그아웃 성공 여부와 관계없이 finally에서 로컬 인증 정보를 정리하도록 교체한다.
    try {
      await api.post('/auth/logout');
    } catch {
      // 서버 로그아웃 실패와 관계없이 로컬 인증 정보는 제거한다.
    } finally {
      clearSession();
      authInitialized.value = true;
    }
    // [정적 로직 검사 결과] 서버 오류가 발생해도 브라우저에 오래된 로그인 상태가 남지 않는다.
  };

  // [인증 복구 작업 적용 위치: store 반환 객체]
  // 실제 적용 시 아래 세 항목을 기존 반환 객체에 추가한다.
  // authInitialized, restoreSession, clearSession,
  // [정적 로직 검사 결과] 라우터와 Axios 인터셉터가 store 내부 상태를 직접 수정하지 않고 공개 action을 사용한다.
  // [검증 결과] 주석 추가 후 `npm.cmd run build`가 성공했으며 Refresh 응답과 /users/me 백엔드 경로가 존재함을 확인했다.
  return {
    accessToken,
    user,
    isLoggedIn,
    login,
    socialLogin,
    signup,
    setAccessToken,
    setUser,
    logout,
    authInitialized,
    restoreSession,
    clearSession, };
});
