import axios from 'axios';
import { useAuthStore } from '../stores/auth';

// [인증 복구 작업 적용 위치: Axios 인스턴스 생성 바로 위]
// 실제 적용 시 API 기본 주소를 한 곳에서 사용하도록 아래 상수와 Refresh 요청 함수를 추가한다.
// Refresh 요청은 공통 api 인스턴스를 사용하지 않아 401 응답 인터셉터에 다시 진입하는 순환을 방지한다.
const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

export const refreshAccessToken = () =>
  axios.post(
    `${API_BASE_URL}/auth/refresh`,
    {},
    { withCredentials: true },
  );
// [정적 로직 검사 결과] 허용된 Axios만 사용하며 Refresh Token은 HttpOnly 쿠키로 전송되어 JS에서 직접 접근하지 않는다.
// [검증 결과] 주석 추가 후 `npm.cmd run build`가 성공하여 현재 실행 코드에 문법 및 빌드 오류가 없음을 확인했다.

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1',
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true,
});

api.interceptors.request.use((config) => {
  const authStore = useAuthStore();
  if (authStore.accessToken) {
    config.headers.Authorization = `Bearer ${authStore.accessToken}`;
  }
  return config;
});

// [동시 401 처리 적용 위치: 기존 isRefreshing 변수와 응답 인터셉터 전체]
// 실제 적용 시 바로 아래의 `let isRefreshing = false;`부터 기존 response interceptor 끝까지 제거하고
// 다음 공유 Promise 기반 코드로 교체한다. 기존 블록 안에 중첩해서 추가하지 않는다.
//
let refreshPromise = null;

const getRefreshedAccessToken = () => {
  if (!refreshPromise) {
    refreshPromise = refreshAccessToken()
      .then(({ data }) => {
        const authStore = useAuthStore();
        authStore.setAccessToken(data.accessToken);
        return data.accessToken;
      })
      .catch((error) => {
        const authStore = useAuthStore();
        authStore.clearSession();
        throw error;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
};

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const shouldRefresh =
      error.response?.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !['/auth/login', '/auth/register'].includes(originalRequest.url);

    if (!shouldRefresh) {
      return Promise.reject(error);
    }

    originalRequest._retry = true;

    try {
      const accessToken = await getRefreshedAccessToken();
      originalRequest.headers.Authorization = `Bearer ${accessToken}`;
      return api(originalRequest);
    } catch {
      return Promise.reject(error);
    }
  },
);
// [정적 로직 검사 결과]
// - 동시에 발생한 401 요청은 하나의 refreshPromise를 공유하므로 Refresh Token Rotation 요청이 중복되지 않는다.
// - 각 요청은 갱신된 Access Token을 자신의 Authorization 헤더에 설정한 뒤 한 번만 재요청한다.
// - _retry가 설정된 재요청은 다시 Refresh 분기로 들어가지 않아 무한 반복을 방지한다.
// - 로그인과 회원가입의 401 응답은 인증 실패로 그대로 반환하여 불필요한 Refresh 요청을 만들지 않는다.
// - Refresh 실패 시 공개된 Pinia clearSession action으로 로컬 인증 상태를 한 번만 정리한다.
// - Axios와 기존 Pinia store만 사용하므로 새로운 의존성과 화면 코드 변경이 필요하지 않는다.
// [검증 결과] 주석 추가 후 `npm.cmd run build`가 성공했으며 제안 코드의 store action과 Refresh 함수 참조가 모두 존재함을 확인했다.

// 기존 코드
// let isRefreshing = false;

// api.interceptors.response.use(
//   (response) => response,
//   async (error) => {
//     const originalRequest = error.config;
//     if (error.response?.status === 401 && !originalRequest._retry && !isRefreshing) {
//       originalRequest._retry = true;
//       isRefreshing = true;
//       try {
//         // [인증 복구 작업 적용 위치: 기존 Refresh Token 직접 요청]
//         const { data } = await refreshAccessToken();
       
//         const authStore = useAuthStore();
//         authStore.setAccessToken(data.accessToken);
//         originalRequest.headers.Authorization = `Bearer ${data.accessToken}`;
//         return api(originalRequest);
//       } catch {
//         const authStore = useAuthStore();
//         // [인증 복구 작업 적용 위치: Refresh 실패 처리]
//         // 실제 적용 시 서버 logout을 다시 호출하는 authStore.logout() 대신 로컬 상태만 정리한다.
//         authStore.clearSession();
//         // authStore.logout();
//       } finally {
//         isRefreshing = false;
//       }
//     }
//     return Promise.reject(error);
//   },
// );

export default api;
