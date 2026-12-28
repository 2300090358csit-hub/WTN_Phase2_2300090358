# Day 15 · React components and JSX

Use Node.js 22.12+ and npm. From this directory run `npm ci`, then `npm run dev`. Open the local URL printed by Vite. Run `npm run build` to create the production bundle.

The package.json file defines scripts and dependencies. Vite serves public/book.svg directly. index.html provides the root element. src/main.jsx mounts App from src/App.jsx, while src/style.css defines the responsive layout.

Header, StudentList, StudentDetails and Footer compose the directory. StudentList uses one reusable StudentCard per sample record. Select any of the five students to change the detail panel. App owns the selected record and passes it down through props.

[Browser checks](results.txt) · [Mobile layout](screenshots/mobile.png)

![Desktop preview](screenshots/desktop.png)
