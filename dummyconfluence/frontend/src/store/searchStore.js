import { create } from 'zustand';

export const useSearchStore = create((set) => ({
  searchQuery: '',
  searchResults: null,
  setSearchQuery: (q) => set({ searchQuery: q }),
  setSearchResults: (results) => set({ searchResults: results }),
  clearSearch: () => set({ searchQuery: '', searchResults: null }),
}));
