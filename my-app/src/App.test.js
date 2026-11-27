import { render, screen } from '@testing-library/react';
import App from './App';

test('renders the AquaCare public landing page', () => {
  render(<App />);
  expect(screen.getByRole('heading', { name: /mỗi ngày là một ngày/i })).toBeInTheDocument();
});
