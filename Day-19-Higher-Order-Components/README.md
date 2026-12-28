# Day 19 · Course directory

A normal list renders its props. The withLogger higher-order component wraps both lists to add console logging. Filter owns the search state and calls its render prop with the query, so the caller controls layout.

Use Node.js 22.12+ and npm. Run `npm ci`, then `npm run dev`. Run `npm run build` to create the production bundle.

[Browser checks](results.txt)

![Browser output](screenshots/output.png)
