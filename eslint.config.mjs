import { fixupConfigRules, includeIgnoreFile } from '@eslint/compat';
import { FlatCompat } from '@eslint/eslintrc';
import js from '@eslint/js';
import prettier from 'eslint-plugin-prettier';
import { defineConfig } from 'eslint/config';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const compat = new FlatCompat({
	baseDirectory: __dirname,
	recommendedConfig: js.configs.recommended,
	allConfig: js.configs.all,
});

export default defineConfig([
	includeIgnoreFile(path.resolve(__dirname, '.prettierignore')),
	{
		// Also brings the parser for TypeScript. Without it, ESLint skips
		// .ts and .tsx files and reports nothing.
		extends: fixupConfigRules(compat.extends('@react-native', 'prettier')),
		plugins: { prettier },
		rules: {
			'react/react-in-jsx-scope': 'off',
			// Options come from .prettierrc, resolved by eslint-plugin-prettier
			'prettier/prettier': 'error',
		},
	},
	{
		ignores: [
			'node_modules/',
			'lib/',
		],
	},
]);
