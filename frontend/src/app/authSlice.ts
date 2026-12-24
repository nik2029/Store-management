import { createSlice, type PayloadAction } from '@reduxjs/toolkit';

export interface AuthUserSummary {
  userId: string;
  email: string;
  fullName: string;
  roles: string[];
  allowedStoreIds: string[];
}

interface AuthState {
  accessToken: string | null;
  user: AuthUserSummary | null;
  activeStoreId: string | null;
}

const initialState: AuthState = {
  accessToken: null,
  user: null,
  activeStoreId: null,
};

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setSession(
      state,
      action: PayloadAction<{ accessToken: string; user: AuthUserSummary }>
    ) {
      state.accessToken = action.payload.accessToken;
      state.user = action.payload.user;
      if (!state.activeStoreId && action.payload.user.allowedStoreIds.length > 0) {
        state.activeStoreId = action.payload.user.allowedStoreIds[0];
      }
    },
    setActiveStoreId(state, action: PayloadAction<string | null>) {
      state.activeStoreId = action.payload;
    },
    clearSession(state) {
      state.accessToken = null;
      state.user = null;
      state.activeStoreId = null;
    },
  },
});

export const { setSession, setActiveStoreId, clearSession } = authSlice.actions;
export default authSlice.reducer;
