// App-wide session config (scaffold: in-memory; production uses secure storage
// + OIDC login). Holds the API base URL, bearer token and fulfilling store id.
class Session {
  static String baseUrl = 'http://10.0.2.2:8080/api/v1';
  static String token = '';
  static String storeId = '';
}
