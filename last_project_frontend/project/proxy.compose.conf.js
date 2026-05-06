const target = 'http://backend:8080';

module.exports = {
  '/api': {
    target,
    changeOrigin: true,
    secure: false
  }
};
