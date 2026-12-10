import { Component, type ErrorInfo, type ReactNode } from 'react';
import { ErrorState } from '@/design-system';

interface State {
  error: Error | null;
}

/** One broken screen never breaks the app shell (ARCHITECTURE §14.2, AGENTS §7.2). */
export class RouteErrorBoundary extends Component<{ children: ReactNode }, State> {
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Route render error', error, info.componentStack);
  }

  render() {
    if (this.state.error) {
      const chunkFailed = /Loading chunk|dynamically imported module/i.test(this.state.error.message);
      return (
        <div style={{ paddingTop: 72 }}>
          <ErrorState
            title="Couldn't show this page"
            reason={chunkFailed ? 'HOMI was updated. Reload to get the latest version.' : 'Something went wrong. Please try again.'}
            onRetry={() => (chunkFailed ? window.location.reload() : this.setState({ error: null }))}
          />
        </div>
      );
    }
    return this.props.children;
  }
}
