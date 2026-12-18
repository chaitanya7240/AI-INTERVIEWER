// Each exercise has a prompt, optional snippet, correct choice, distractors and a worked explanation.
const drills = {
    aptitude: {
        Quantitative: [
            ["A price rises from ₹800 to ₹920. What is the percentage increase?", "", "15%", ["12%","20%","13%"], "The increase is ₹120. Divide by the original ₹800 and multiply by 100."],
            ["A can finish a task in 12 days and B in 6. How long do they take together at constant rates?", "", "4 days", ["3 days","6 days","9 days"], "Their daily rates add to 1/12 + 1/6 = 1/4 of the task."],
            ["A bag contains 3 red and 2 blue balls. Two are drawn without replacement. What is the chance both are red?", "", "3/10", ["9/25","2/5","3/5"], "The first chance is 3/5. After a red ball is removed the second chance is 2/4. Multiply them."],
            ["Two salaries are in the ratio 3 to 5. Their total is ₹48,000. What is the smaller salary?", "", "₹18,000", ["₹16,000","₹24,000","₹30,000"], "Eight parts equal ₹48,000. Each part is ₹6,000 and the smaller salary is three parts."]
        ],
        Logical: [
            ["The differences increase by two each time. Find the next term in 3, 8, 15, 24, …", "", "35", ["33","34","36"], "The gaps are 5, 7, 9. The next gap is 11, so add 11 to 24."],
            ["All testers are employees. No employee is a visitor. Which statement must be true?", "", "No tester is a visitor", ["Every employee is a tester","Some testers are visitors","All visitors are testers"], "Testers belong to the employee group and visitors cannot belong to that group."],
            ["Ravi faces north, turns right, then turns left twice. Which direction is he facing?", "", "West", ["North","South","East"], "The directions after each turn are east, north and west."],
            ["Four people stand in a line. A is before B, C is after B and D is before A. Who is third?", "", "B", ["A","C","D"], "The rules force the order D, A, B, C."]
        ],
        Verbal: [
            ["Choose the correct verb. Each of the candidates ___ a laptop.", "", "has", ["have","are","were"], "The subject is the singular word each."],
            ["Choose the closest meaning of concise.", "", "Brief and clear", ["Complex","Uncertain","Very detailed"], "A concise answer explains the point in few words."],
            ["Choose the correct sentence.", "", "She has worked here since 2022.", ["She has worked here for 2022.","She work here since 2022.","She working here since 2022."], "Since introduces a starting point. Present perfect describes work continuing into the present."],
            ["The team released the fix ___ all tests passed. Choose the word that shows the fix came later.", "", "after", ["before","unless","although"], "After puts the completed tests first and the release second."]
        ]
    },
    coding: {
        Java: [
            ["Complete the condition to add only even numbers, including negative ones.", "int sum = 0;\nfor (int n : nums) {\n    if (___) sum += n;\n}", "n % 2 == 0", ["n / 2 == 0","n % 2 == 1","n > 0"], "Even numbers have zero remainder. For [-2, 3, 4] the result is 2."],
            ["Which condition compares string contents safely when either value may be null?", "String a = new String(\"Java\");\nString b = \"Java\";\nif (___) System.out.println(\"match\");", "java.util.Objects.equals(a, b)", ["a == b","a.equals(b)","a != b"], "Objects.equals compares contents and handles a null first value. The == operator compares references."],
            ["What does this print?", "int[] nums = {2, 5, 8};\nint result = 0;\nfor (int i = 0; i < nums.length; i += 2)\n    result += nums[i];\nSystem.out.println(result);", "10", ["15","8","7"], "The loop visits indexes 0 and 2. It adds 2 and 8."],
            ["Complete the expression to count each word, including its first occurrence.", "Map<String,Integer> counts = new HashMap<>();\nfor (String word : words)\n    counts.put(word, ___);", "counts.getOrDefault(word, 0) + 1", ["counts.get(word) + 1","counts.size() + 1","1"], "The first occurrence starts at zero. The list [a, b, a] produces counts a=2 and b=1."]
        ],
        Python: [
            ["Complete the palindrome test for a case-sensitive string.", "def palindrome(s):\n    return s == ___", "s[::-1]", ["s[1:]","s[:-1]","s[::1]"], "A negative step visits the string backwards. Both level and the empty string pass."],
            ["What does this print?", "a = [3, 1, 3, 2]\nprint(len(set(a)))", "3", ["4","2","1"], "A set keeps only the distinct values 1, 2 and 3."],
            ["Which range includes every integer from 1 through n for factorial?", "result = 1\nfor i in ___:\n    result *= i", "range(1, n + 1)", ["range(n)","range(1, n)","range(0, n + 1)"], "The stop value is excluded. Starting at one avoids multiplying by zero. For n=0 the result stays one."],
            ["Complete the expression to keep only positive values.", "values = [-2, 0, 4, 7]\nprint([x for x in values if ___])", "x > 0", ["x >= 0","x < 0","x != 0"], "Only 4 and 7 are greater than zero. The other conditions include zero or negative numbers."]
        ],
        SQL: [
            ["Complete the query to find the second highest distinct salary.", "SELECT MAX(salary) FROM employee\nWHERE salary ___ (SELECT MAX(salary) FROM employee);", "<", ["<=",">","="], "Removing every row tied for first leaves the second distinct value as the maximum. For 90, 90, 80 the result is 80."],
            ["Which clause keeps only duplicate email groups?", "SELECT email, COUNT(*) FROM users\nGROUP BY email\n___ COUNT(*) > 1;", "HAVING", ["WHERE","ORDER BY","LIMIT"], "HAVING filters groups after aggregation. WHERE filters individual input rows."],
            ["Keep every customer, including customers without orders.", "SELECT c.name, o.id FROM customers c\n___ orders o ON c.id = o.customer_id;", "LEFT JOIN", ["INNER JOIN","RIGHT JOIN","CROSS JOIN"], "A left join keeps all rows from customers and fills unmatched order columns with NULL."],
            ["Which expression counts only non-null salaries?", "SELECT ___ FROM employees;", "COUNT(salary)", ["COUNT(*)","SUM(salary)","COUNT(1)"], "COUNT(column) ignores NULL values. For 10, NULL and 20 the count is 2."]
        ]
    }
};
