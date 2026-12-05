import { Component, type ErrorInfo, type ReactNode } from 'react';

/** Last line of defence: a render error shows a friendly page instead of a blank screen. */
export class ErrorBoundary extends Component<{ children: ReactNode }, { error: Error | null }> {
  state = { error: null as Error | null };

  static getDerivedStateFromError(error: Error) {
    return { error };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('UI error', error, info.componentStack);
  }

  render() {
    if (!this.state.error) return this.props.children;
    return (
      <div className="container page">
        <div className="state state-error" role="alert">
          <div className="state-icon" aria-hidden="true">!</div>
          <h3>Something went wrong · Бірдеңе дұрыс болмады · Что-то пошло не так</h3>
          <p>{this.state.error.message}</p>
          <button className="btn btn-primary" onClick={() => window.location.assign('/')}>Home</button>
        </div>
      </div>
    );
  }
}
