export function setSessionStorage(key,obj){
 // setSessionStorage.setItem(key,JSON.stringify(obj))
  sessionStorage.setItem(key,JSON.stringify(obj))
}
export function getSessionStorage(key){
  const str =sessionStorage.getItem(key);
  if(str==null||str=='null'||str==undefined||str=='undefined'){
    return null;
  }
  return JSON.parse(str);
}