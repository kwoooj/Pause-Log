import api from './index';

export const searchBooks = (keyword, page = 1, queryType = 'Keyword') =>
  api.get('/books/search', { params: { keyword, page, queryType } });

export const searchLocalBooks = (keyword) => api.get('/books/local-search', { params: { keyword } });

export const getBookDetail = (isbn) => api.get(`/books/${isbn}`);

export const generateBookSummary = (isbn) => api.post(`/books/${isbn}/summary`);

export const registerBook = (bookData) => api.post('/books', bookData);

export const addBookToLibrary = (isbn, status = 'WISH') => api.post('/library', { isbn, status });

export const fetchLibrary = (status) => api.get('/library', { params: status ? { status } : {} });

export const updateLibraryBook = (userBookId, payload) => api.put(`/library/${userBookId}`, payload);

export const removeLibraryBook = (userBookId) => api.delete(`/library/${userBookId}`);
