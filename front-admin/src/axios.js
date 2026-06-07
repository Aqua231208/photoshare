import axios from "axios";
import { getSessionStorage } from "./common";

// 创建axios实例
const instance = axios.create({
  baseURL: '/api/v1',
  timeout: 10000
})

// 请求拦截器
instance.interceptors.request.use(function(config){
  let token = getSessionStorage('token');
  if(token){
    // 根据接口文档，使用Authorization Bearer格式
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
}, function (error) {
  return Promise.reject(error);
})

// 响应拦截器
instance.interceptors.response.use(
  function(response) {
    // 统一处理响应
    const res = response.data;
    if (res.code === 200) {
      return response;
    } else if (res.code === 401) {
      // Token失效，清除登录信息并跳转到登录页
      sessionStorage.clear();
      window.location.href = '/login';
      return Promise.reject(new Error(res.msg || '未登录或Token已失效'));
    } else if (res.code === 403) {
      return Promise.reject(new Error(res.msg || '无权限操作'));
    } else {
      return Promise.reject(new Error(res.msg || '请求失败'));
    }
  },
  function(error) {
    // 处理HTTP错误
    if (error.response) {
      const res = error.response.data;
      if (error.response.status === 401) {
        sessionStorage.clear();
        window.location.href = '/login';
        return Promise.reject(new Error(res?.msg || '未登录或Token已失效'));
      }
      return Promise.reject(new Error(res?.msg || '请求失败'));
    }
    return Promise.reject(error);
  }
)

export default instance;